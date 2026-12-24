package com.kimkimkimjeonjeoni.domain.coupon.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponIssueResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CustomerCouponEventListResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CustomerCouponListResponse;
import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CouponEvent;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponStatus;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CustomerCouponStatus;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponIssueType;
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

	// 선착순 쿠폰 목록: 발급 중지되지 않았고 발급 기간이 끝나지 않은 이벤트 (오픈 예정, 소진 포함)
	public PageResponse<CustomerCouponEventListResponse> findCouponEventList(Pageable pageable) {
		return PageResponse.from(
			couponEventRepository.findByCouponStatusAndCouponIssueEndAtAfter(CouponStatus.ACTIVE, LocalDateTime.now(),
				pageable),
			CustomerCouponEventListResponse::from);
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

		CouponEvent couponEvent = couponEventRepository.findByCouponId(couponId)
			.orElseThrow(() -> new BusinessException(CouponErrorCode.COUPON_EVENT_NOT_FOUND));
		if (now.isBefore(couponEvent.getOpenAt())) {
			throw new BusinessException(CouponErrorCode.COUPON_EVENT_NOT_OPENED);
		}

		Coupon coupon = couponRepository.findByIdForUpdate(couponId)
			.orElseThrow(() -> new BusinessException(CouponErrorCode.COUPON_NOT_FOUND));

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

	// 플랫폼 쿠폰 검증
	public void validatePlatformCoupon(Long customerId, Long platformCouponId) {
		// 본인 쿠폰인지 검증
		CustomerCoupon customerCoupon = findCustomerCouponList(customerId, List.of(platformCouponId)).get(0);

		// 사용 가능 여부
		customerCoupon.validateUsable(LocalDateTime.now());
		if (customerCoupon.getCoupon().getIssueType() != CouponIssueType.PLATFORM) {
			throw new BusinessException(CouponErrorCode.COUPON_NOT_APPLICABLE);
		}
	}

	// 셀러 쿠폰 검증 : Map<쿠폰 ID, 적용할 상품의 브랜드 ID>
	public void validateSellerCouponList(Long customerId, Map<Long, Long> sellerCouponIds) {

		// 본인 쿠폰인지 검증
		List<CustomerCoupon> customerCoupons = findCustomerCouponList(customerId, sellerCouponIds.keySet());
		LocalDateTime now = LocalDateTime.now();

		// 각 쿠폰 검증 (IssueType + brand)
		for (CustomerCoupon customerCoupon : customerCoupons) {
			customerCoupon.validateUsable(now);
			Coupon coupon = customerCoupon.getCoupon();
			Long brandId = sellerCouponIds.get(customerCoupon.getId());
			if (coupon.getIssueType() != CouponIssueType.SELLER || !coupon.getBrandId().equals(brandId)) {
				throw new BusinessException(CouponErrorCode.COUPON_NOT_APPLICABLE);
			}
		}
	}

	// 할인 계산
	public long calculateDiscount(Long customerCouponId, long amount) {
		CustomerCoupon customerCoupon = customerCouponRepository.findById(customerCouponId)
			.orElseThrow(() -> new BusinessException(CouponErrorCode.COUPON_NOT_FOUND));
		return customerCoupon.getCoupon().calculateDiscount(amount);
	}

	// 본인 쿠폰 조회 (없거나 남의 쿠폰이면 에러)
	private List<CustomerCoupon> findCustomerCouponList(Long customerId, Collection<Long> customerCouponIds) {
		List<CustomerCoupon> customerCoupons = customerCouponRepository.findAllByCustomerIdAndCustomerCouponIds(
			customerId, customerCouponIds);
		if (customerCoupons.size() != customerCouponIds.size()) {
			throw new BusinessException(CouponErrorCode.COUPON_NOT_FOUND);
		}
		return customerCoupons;
	}
}
