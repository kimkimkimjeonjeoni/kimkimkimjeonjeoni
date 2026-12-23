package com.kimkimkimjeonjeoni.domain.coupon.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.request.CouponCreateRequest;
import com.kimkimkimjeonjeoni.domain.coupon.dto.request.CouponEventCreateRequest;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponCreateResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponEventCreateResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponEventListResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponListResponse;
import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CouponEvent;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponIssueType;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CouponEventRepository;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CouponRepository;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CustomerCouponRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CouponService {

	private static final BigDecimal MAX_DISCOUNT_RATE = BigDecimal.valueOf(100);

	private final CouponRepository couponRepository;
	private final CouponEventRepository couponEventRepository;
	private final CustomerCouponRepository customerCouponRepository;

	// 플랫폼 쿠폰 생성
	@Transactional
	public CouponCreateResponse createPlatformCoupon(Long adminId, CouponCreateRequest request) {
		validateDiscountValue(request.getDiscountType(), request.getDiscountValue());
		validateCouponPeriod(request);

		Coupon coupon = Coupon.create(CouponIssueType.PLATFORM, null, adminId, request.getName(),
			request.getDiscountType(), request.getDiscountValue(), request.getMaxDiscountAmount(),
			request.getMinOrderAmount(), request.getTotalQuantity(), request.getIssueStartAt(),
			request.getIssueEndAt(), request.getValidStartAt(), request.getValidEndAt(), request.isStackable());

		return CouponCreateResponse.from(couponRepository.save(coupon));
	}

	// 플랫폼 쿠폰 목록
	public PageResponse<CouponListResponse> findPlatformCouponList(Pageable pageable) {
		return PageResponse.from(couponRepository.findAllByIssueType(CouponIssueType.PLATFORM, pageable),
			CouponListResponse::from);
	}

	// 선착순 이벤트 등록 (쿠폰 1개당 이벤트 1개)
	@Transactional
	public CouponEventCreateResponse createCouponEvent(Long adminId, CouponEventCreateRequest request) {
		Coupon coupon = couponRepository.findById(request.getCouponId())
			.orElseThrow(() -> new BusinessException(CouponErrorCode.COUPON_NOT_FOUND));

		if (coupon.getIssueType() != CouponIssueType.PLATFORM) {
			throw new BusinessException(CouponErrorCode.INVALID_COUPON_ISSUER);
		}
		if (couponEventRepository.existsByCouponId(coupon.getId())) {
			throw new BusinessException(CouponErrorCode.COUPON_EVENT_ALREADY_EXISTS);
		}
		if (request.getOpenAt().isBefore(coupon.getIssueStartAt())
			|| request.getOpenAt().isAfter(coupon.getIssueEndAt())) {
			throw new BusinessException(CouponErrorCode.INVALID_COUPON_EVENT_OPEN_AT);
		}

		CouponEvent couponEvent = CouponEvent.create(coupon, request.getName(), request.getOpenAt(), adminId);
		return CouponEventCreateResponse.from(couponEventRepository.save(couponEvent));
	}

	// 선착순 이벤트 목록
	public PageResponse<CouponEventListResponse> findCouponEventList(Pageable pageable) {
		return PageResponse.from(couponEventRepository.findAll(pageable), CouponEventListResponse::from);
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

	// 할인 계산
	public long calculateDiscount(Long customerCouponId, long amount) {
		CustomerCoupon customerCoupon = customerCouponRepository.findById(customerCouponId)
			.orElseThrow(() -> new BusinessException(CouponErrorCode.COUPON_NOT_FOUND));
		return customerCoupon.getCoupon().calculateDiscount(amount);
	}

	// 정률 할인은 1~100%
	private void validateDiscountValue(CouponDiscountType discountType, BigDecimal discountValue) {
		if (discountType == CouponDiscountType.RATE && discountValue.compareTo(MAX_DISCOUNT_RATE) > 0) {
			throw new BusinessException(CouponErrorCode.INVALID_DISCOUNT_VALUE);
		}
	}

	// 시작 < 종료, 발급 종료 ≤ 유효 종료
	private void validateCouponPeriod(CouponCreateRequest request) {
		if (!request.getIssueStartAt().isBefore(request.getIssueEndAt())
			|| !request.getValidStartAt().isBefore(request.getValidEndAt())
			|| request.getIssueEndAt().isAfter(request.getValidEndAt())) {
			throw new BusinessException(CouponErrorCode.INVALID_COUPON_PERIOD);
		}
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
