package com.kimkimkimjeonjeoni.domain.coupon.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.BrandErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;
import com.kimkimkimjeonjeoni.domain.coupon.dto.request.CouponCreateRequest;
import com.kimkimkimjeonjeoni.domain.coupon.dto.request.CouponEventCreateRequest;
import com.kimkimkimjeonjeoni.domain.coupon.dto.request.CouponStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.coupon.dto.request.CouponUpdateRequest;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponCreateResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponDetailResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponEventCreateResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponEventListResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponListResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponStatusUpdateResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponUpdateResponse;
import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CouponEvent;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponIssueType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponStatus;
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
	private final BrandRepository brandRepository;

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

	// 플랫폼 쿠폰 수정 (보낸 필드만 바꾼다)
	// 선착순 발급과 같은 쿠폰 행을 바꾸므로 발급과 같은 락으로 잠근다. 잠그지 않으면 발급 중에 읽은
	// 발급 수량으로 덮어써서 발급 수량이 줄어들 수 있다
	@Transactional
	public CouponUpdateResponse updatePlatformCoupon(Long couponId, CouponUpdateRequest request) {
		Coupon coupon = findPlatformCouponForUpdate(couponId);

		CouponDiscountType discountType = valueOrDefault(request.getDiscountType(), coupon.getDiscountType());
		BigDecimal discountValue = valueOrDefault(request.getDiscountValue(), coupon.getDiscountValue());
		LocalDateTime issueStartAt = valueOrDefault(request.getIssueStartAt(), coupon.getIssueStartAt());
		LocalDateTime issueEndAt = valueOrDefault(request.getIssueEndAt(), coupon.getIssueEndAt());
		LocalDateTime validStartAt = valueOrDefault(request.getValidStartAt(), coupon.getValidStartAt());
		LocalDateTime validEndAt = valueOrDefault(request.getValidEndAt(), coupon.getValidEndAt());
		validateDiscountValue(discountType, discountValue);
		validateCouponPeriod(issueStartAt, issueEndAt, validStartAt, validEndAt);
		// 등록된 선착순 이벤트가 있으면, 오픈 시각이 바뀐 발급 기간 안에 있어야 한다
		couponEventRepository.findByCouponId(couponId)
			.ifPresent(event -> validateOpenAt(event.getOpenAt(), issueStartAt, issueEndAt));

		coupon.update(valueOrDefault(request.getName(), coupon.getName()), discountType, discountValue,
			valueOrDefault(request.getMaxDiscountAmount(), coupon.getMaxDiscountAmount()),
			valueOrDefault(request.getMinOrderAmount(), coupon.getMinOrderAmount()),
			valueOrDefault(request.getTotalQuantity(), coupon.getTotalQuantity()), issueStartAt, issueEndAt,
			validStartAt, validEndAt, valueOrDefault(request.getStackable(), coupon.isStackable()));
		return CouponUpdateResponse.from(coupon);
	}

	// 플랫폼 쿠폰 발급 중지 (이미 받은 쿠폰은 유효기간까지 쓸 수 있다)
	// 발급과 동시에 들어올 수 있어서 같은 락으로 잠근다. 중지 뒤 발급 요청은 COUPON-001
	@Transactional
	public CouponStatusUpdateResponse updatePlatformCouponStatus(Long couponId, CouponStatusUpdateRequest request) {
		if (request.getStatus() != CouponStatus.STOPPED) {
			throw new BusinessException(CouponErrorCode.INVALID_COUPON_STATUS);
		}
		Coupon coupon = findPlatformCouponForUpdate(couponId);
		coupon.stop();
		return CouponStatusUpdateResponse.from(coupon);
	}

	// 셀러 쿠폰 생성 (issueType = SELLER, brandId는 로그인한 셀러의 브랜드로 서버가 채운다)
	@Transactional
	public CouponCreateResponse createSellerCoupon(Long sellerId, CouponCreateRequest request) {
		Long brandId = findMyBrandId(sellerId);
		validateDiscountValue(request.getDiscountType(), request.getDiscountValue());
		validateCouponPeriod(request);

		Coupon coupon = Coupon.create(CouponIssueType.SELLER, brandId, null, request.getName(),
			request.getDiscountType(), request.getDiscountValue(), request.getMaxDiscountAmount(),
			request.getMinOrderAmount(), request.getTotalQuantity(), request.getIssueStartAt(),
			request.getIssueEndAt(), request.getValidStartAt(), request.getValidEndAt(), request.isStackable());

		return CouponCreateResponse.from(couponRepository.save(coupon));
	}

	// 셀러 쿠폰 목록 (내 브랜드 쿠폰만, 중지 포함)
	public PageResponse<CouponListResponse> findSellerCouponList(Long sellerId, Pageable pageable) {
		Long brandId = findMyBrandId(sellerId);
		return PageResponse.from(
			couponRepository.findAllByIssueTypeAndBrandId(CouponIssueType.SELLER, brandId, pageable),
			CouponListResponse::from);
	}

	// 셀러 쿠폰 상세
	public CouponDetailResponse findSellerCoupon(Long sellerId, Long couponId) {
		Long brandId = findMyBrandId(sellerId);
		Coupon coupon = couponRepository.findById(couponId)
			.filter(found -> found.isSellerCouponOf(brandId))
			.orElseThrow(() -> new BusinessException(CouponErrorCode.COUPON_NOT_FOUND));
		return CouponDetailResponse.from(coupon);
	}

	// 셀러 쿠폰 발급 중지 (플랫폼 쿠폰 중지와 같은 락, 같은 엔티티 메서드)
	@Transactional
	public CouponStatusUpdateResponse updateSellerCouponStatus(Long sellerId, Long couponId,
		CouponStatusUpdateRequest request) {
		if (request.getStatus() != CouponStatus.STOPPED) {
			throw new BusinessException(CouponErrorCode.INVALID_COUPON_STATUS);
		}
		Long brandId = findMyBrandId(sellerId);
		Coupon coupon = couponRepository.findByIdForUpdate(couponId)
			.filter(found -> found.isSellerCouponOf(brandId))
			.orElseThrow(() -> new BusinessException(CouponErrorCode.COUPON_NOT_FOUND));
		coupon.stop();
		return CouponStatusUpdateResponse.from(coupon);
	}

	// 선착순 이벤트 등록 (쿠폰 1개당 이벤트 1개)
	@Transactional
	public CouponEventCreateResponse createCouponEvent(Long adminId, CouponEventCreateRequest request) {
		// 쿠폰 수정과 같은 락으로 잠가서, 발급 기간을 확인하는 사이에 기간이 바뀌지 않게 한다
		Coupon coupon = couponRepository.findByIdForUpdate(request.getCouponId())
			.orElseThrow(() -> new BusinessException(CouponErrorCode.COUPON_NOT_FOUND));

		if (coupon.getIssueType() != CouponIssueType.PLATFORM) {
			throw new BusinessException(CouponErrorCode.INVALID_COUPON_ISSUER);
		}
		if (couponEventRepository.existsByCouponId(coupon.getId())) {
			throw new BusinessException(CouponErrorCode.COUPON_EVENT_ALREADY_EXISTS);
		}
		validateOpenAt(request.getOpenAt(), coupon.getIssueStartAt(), coupon.getIssueEndAt());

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
		validateCouponPeriod(request.getIssueStartAt(), request.getIssueEndAt(), request.getValidStartAt(),
			request.getValidEndAt());
	}

	private void validateCouponPeriod(LocalDateTime issueStartAt, LocalDateTime issueEndAt,
		LocalDateTime validStartAt, LocalDateTime validEndAt) {
		if (!issueStartAt.isBefore(issueEndAt) || !validStartAt.isBefore(validEndAt)
			|| issueEndAt.isAfter(validEndAt)) {
			throw new BusinessException(CouponErrorCode.INVALID_COUPON_PERIOD);
		}
	}

	// 선착순 이벤트 오픈 시각은 쿠폰 발급 기간 안이어야 한다
	private void validateOpenAt(LocalDateTime openAt, LocalDateTime issueStartAt, LocalDateTime issueEndAt) {
		if (openAt.isBefore(issueStartAt) || openAt.isAfter(issueEndAt)) {
			throw new BusinessException(CouponErrorCode.INVALID_COUPON_EVENT_OPEN_AT);
		}
	}

	// 셀러와 브랜드는 1:1 (Brand.sellerId). 브랜드가 없거나 삭제됐으면 쿠폰을 다룰 수 없다
	private Long findMyBrandId(Long sellerId) {
		return brandRepository.findBySellerId(sellerId)
			.filter(brand -> !brand.isDeleted())
			.map(Brand::getId)
			.orElseThrow(() -> new BusinessException(BrandErrorCode.BRAND_NOT_FOUND));
	}

	// 셀러 쿠폰은 관리자 API에서 없는 쿠폰으로 본다
	private Coupon findPlatformCouponForUpdate(Long couponId) {
		Coupon coupon = couponRepository.findByIdForUpdate(couponId)
			.orElseThrow(() -> new BusinessException(CouponErrorCode.COUPON_NOT_FOUND));
		if (!coupon.isPlatformCoupon()) {
			throw new BusinessException(CouponErrorCode.COUPON_NOT_FOUND);
		}
		return coupon;
	}

	private <T> T valueOrDefault(T value, T defaultValue) {
		return value == null ? defaultValue : value;
	}

}
