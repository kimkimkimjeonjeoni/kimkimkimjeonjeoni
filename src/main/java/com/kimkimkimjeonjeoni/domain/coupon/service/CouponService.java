package com.kimkimkimjeonjeoni.domain.coupon.service;

import java.math.BigDecimal;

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

}
