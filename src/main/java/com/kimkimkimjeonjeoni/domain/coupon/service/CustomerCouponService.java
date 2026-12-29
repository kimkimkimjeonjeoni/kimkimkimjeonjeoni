package com.kimkimkimjeonjeoni.domain.coupon.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.BrandErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.BrandCouponListResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponIssueResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CustomerCouponEventListResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CustomerCouponListResponse;
import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CouponEvent;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponIssueType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponStatus;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CustomerCouponStatus;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CouponEventRepository;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CouponRepository;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CustomerCouponRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerCouponService {

	private final CouponRepository couponRepository;
	private final CouponEventRepository couponEventRepository;
	private final CustomerCouponRepository customerCouponRepository;
	private final BrandRepository brandRepository;

	// 선착순 쿠폰 목록: 발급 중지되지 않았고 발급 기간이 끝나지 않은 이벤트 (오픈 예정, 소진 포함)
	public PageResponse<CustomerCouponEventListResponse> findCouponEventList(Pageable pageable) {
		return PageResponse.from(
			couponEventRepository.findByCouponStatusAndCouponIssueEndAtAfter(CouponStatus.ACTIVE, LocalDateTime.now(),
				pageable),
			CustomerCouponEventListResponse::from);
	}

	// 브랜드 쿠폰 받기 목록: 없거나 삭제된 브랜드는 404, 지금 받을 수 있는 셀러 쿠폰만 (발급 마감이 가까운 순)
	public List<BrandCouponListResponse> findBrandCouponList(Long brandId) {
		brandRepository.findByIdAndDeletedAtIsNull(brandId)
			.orElseThrow(() -> new BusinessException(BrandErrorCode.BRAND_NOT_FOUND));
		return couponRepository.findIssuableList(CouponIssueType.SELLER, brandId, CouponStatus.ACTIVE,
			LocalDateTime.now())
			.stream()
			.map(BrandCouponListResponse::from)
			.toList();
	}

	// 내 쿠폰함: 상태를 안 보내면 전체, 보내면 그 상태만
	public PageResponse<CustomerCouponListResponse> findCustomerCouponList(Long customerId,
		CustomerCouponStatus status, Pageable pageable) {
		Page<CustomerCoupon> customerCoupons = status == null
			? customerCouponRepository.findByCustomerId(customerId, pageable)
			: customerCouponRepository.findByCustomerIdAndStatus(customerId, status, pageable);
		return PageResponse.from(customerCoupons, CustomerCouponListResponse::from);
	}

	// 사용 가능 쿠폰: 미사용이고 지금 유효기간 안에 있는 쿠폰 (곧 만료되는 순)
	public List<CustomerCouponListResponse> findAvailableCustomerCouponList(Long customerId) {
		return customerCouponRepository.findAvailableList(customerId, CustomerCouponStatus.UNUSED, LocalDateTime.now())
			.stream()
			.map(CustomerCouponListResponse::from)
			.toList();
	}

	// 선착순 쿠폰 발급
	// REPEATABLE READ면 락 전에 만든 스냅샷 때문에 다른 요청이 커밋한 발급 행을 못 봐서 중복 확인을 놓친다
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public CouponIssueResponse issueCoupon(Long customerId, Long couponId) {
		LocalDateTime now = LocalDateTime.now();

		// 선착순 이벤트가 있으면 오픈 시각을 먼저 본다 (오픈 전 요청은 락을 잡지 않고 바로 돌려보낸다)
		Optional<CouponEvent> couponEvent = couponEventRepository.findByCouponId(couponId);
		if (couponEvent.isPresent() && now.isBefore(couponEvent.get().getOpenAt())) {
			throw new BusinessException(CouponErrorCode.COUPON_EVENT_NOT_OPENED);
		}

		Coupon coupon = couponRepository.findByIdForUpdate(couponId)
			.orElseThrow(() -> new BusinessException(CouponErrorCode.COUPON_NOT_FOUND));

		// 플랫폼 쿠폰은 선착순 이벤트로만 받을 수 있고, 셀러 쿠폰은 이벤트 없이 브랜드 쿠폰 목록에서 받는다
		if (coupon.isPlatformCoupon() && couponEvent.isEmpty()) {
			throw new BusinessException(CouponErrorCode.COUPON_EVENT_NOT_FOUND);
		}

		// 락을 기다리는 동안 시간이 지났을 수 있어서 락을 얻은 뒤 시각으로 다시 검증한다
		LocalDateTime issuedAt = LocalDateTime.now();
		coupon.validateIssuable(issuedAt);

		if (customerCouponRepository.existsByCustomerIdAndCouponId(customerId, couponId)) {
			throw new BusinessException(CouponErrorCode.COUPON_ALREADY_ISSUED);
		}

		coupon.increaseIssuedQuantity();
		CustomerCoupon customerCoupon = customerCouponRepository
			.save(CustomerCoupon.create(customerId, coupon, issuedAt));
		return CouponIssueResponse.from(customerCoupon);
	}

	// 유효기간이 지난 미사용 쿠폰 만료 처리 (스케줄러가 호출)
	@Transactional
	public int expireCoupons() {
		return customerCouponRepository.expireAll(CustomerCouponStatus.UNUSED, CustomerCouponStatus.EXPIRED,
			LocalDateTime.now());
	}
}
