package com.kimkimkimjeonjeoni.domain.coupon.entity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponIssueType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "coupons", indexes = @Index(name = "idx_coupon_issue_type_status", columnList = "issue_type, status"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Coupon {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private CouponIssueType issueType;

	// SELLER 쿠폰일 때만 값이 있음 (다른 도메인 → ID 참조)
	private Long brandId;

	// PLATFORM 쿠폰을 만든 관리자 (다른 도메인 → ID 참조)
	private Long createdByAdminId;

	@Column(nullable = false, length = 50)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private CouponDiscountType discountType;

	@Column(nullable = false)
	private BigDecimal discountValue;

	// 정률 쿠폰의 최대 할인액 (선택)
	private BigDecimal maxDiscountAmount;

	@Column(nullable = false)
	private BigDecimal minOrderAmount;

	@Column(nullable = false)
	private int totalQuantity;

	// 발급된 수량 (동시성 제어 대상)
	@Column(nullable = false)
	private int issuedQuantity;

	@Column(nullable = false)
	private LocalDateTime issueStartAt;

	@Column(nullable = false)
	private LocalDateTime issueEndAt;

	@Column(nullable = false)
	private LocalDateTime validStartAt;

	@Column(nullable = false)
	private LocalDateTime validEndAt;

	@Column(nullable = false)
	private boolean stackable;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private CouponStatus status;

	@Builder(access = AccessLevel.PRIVATE)
	private Coupon(CouponIssueType issueType, Long brandId, Long createdByAdminId, String name,
		CouponDiscountType discountType, BigDecimal discountValue, BigDecimal maxDiscountAmount,
		BigDecimal minOrderAmount, int totalQuantity, int issuedQuantity, LocalDateTime issueStartAt,
		LocalDateTime issueEndAt, LocalDateTime validStartAt, LocalDateTime validEndAt, boolean stackable,
		CouponStatus status) {
		this.issueType = issueType;
		this.brandId = brandId;
		this.createdByAdminId = createdByAdminId;
		this.name = name;
		this.discountType = discountType;
		this.discountValue = discountValue;
		this.maxDiscountAmount = maxDiscountAmount;
		this.minOrderAmount = minOrderAmount;
		this.totalQuantity = totalQuantity;
		this.issuedQuantity = issuedQuantity;
		this.issueStartAt = issueStartAt;
		this.issueEndAt = issueEndAt;
		this.validStartAt = validStartAt;
		this.validEndAt = validEndAt;
		this.stackable = stackable;
		this.status = status;
	}

	public static Coupon create(CouponIssueType issueType, Long brandId, Long createdByAdminId, String name,
		CouponDiscountType discountType, BigDecimal discountValue, BigDecimal maxDiscountAmount,
		BigDecimal minOrderAmount, int totalQuantity, LocalDateTime issueStartAt, LocalDateTime issueEndAt,
		LocalDateTime validStartAt, LocalDateTime validEndAt, boolean stackable) {
		return Coupon.builder()
			.issueType(issueType)
			.brandId(brandId)
			.createdByAdminId(createdByAdminId)
			.name(name)
			.discountType(discountType)
			.discountValue(discountValue)
			.maxDiscountAmount(maxDiscountAmount)
			.minOrderAmount(minOrderAmount == null ? BigDecimal.ZERO : minOrderAmount)
			.totalQuantity(totalQuantity)
			.issuedQuantity(0)
			.issueStartAt(issueStartAt)
			.issueEndAt(issueEndAt)
			.validStartAt(validStartAt)
			.validEndAt(validEndAt)
			.stackable(stackable)
			.status(CouponStatus.ACTIVE)
			.build();
	}

	// 발급 가능한지 검사 (발급 중지·발급 기간)
	public void validateIssuable(LocalDateTime now) {
		if (status == CouponStatus.STOPPED) {
			throw new BusinessException(CouponErrorCode.COUPON_STOPPED);
		}
		if (now.isBefore(issueStartAt)) {
			throw new BusinessException(CouponErrorCode.COUPON_NOT_OPENED);
		}
		if (now.isAfter(issueEndAt)) {
			throw new BusinessException(CouponErrorCode.COUPON_ISSUE_ENDED);
		}
	}

	// 발급 수량 +1 (동시성 제어 대상)
	public void increaseIssuedQuantity() {
		if (issuedQuantity >= totalQuantity) {
			throw new BusinessException(CouponErrorCode.COUPON_SOLD_OUT);
		}
		issuedQuantity++;
	}

	// 발급 중지 (ACTIVE → STOPPED)
	public void stop() {
		if (status == CouponStatus.STOPPED) {
			throw new BusinessException(CouponErrorCode.COUPON_ALREADY_STOPPED);
		}
		status = CouponStatus.STOPPED;
	}

	// 쿠폰 정보 수정 (서비스에서 기존 값과 합친 최종 값을 받는다)
	public void update(String name, CouponDiscountType discountType, BigDecimal discountValue,
		BigDecimal maxDiscountAmount, BigDecimal minOrderAmount, int totalQuantity, LocalDateTime issueStartAt,
		LocalDateTime issueEndAt, LocalDateTime validStartAt, LocalDateTime validEndAt, boolean stackable) {
		if (totalQuantity < issuedQuantity) {
			throw new BusinessException(CouponErrorCode.INVALID_TOTAL_QUANTITY);
		}
		// 이미 받은 고객이 있으면 할인 조건과 사용 기간을 바꾸지 않는다
		if (issuedQuantity > 0 && (discountType != this.discountType
			|| !isSameAmount(discountValue, this.discountValue)
			|| !isSameAmount(maxDiscountAmount, this.maxDiscountAmount)
			|| !isSameAmount(minOrderAmount, this.minOrderAmount) || !issueStartAt.isEqual(this.issueStartAt)
			|| !validStartAt.isEqual(this.validStartAt) || !validEndAt.isEqual(this.validEndAt)
			|| stackable != this.stackable)) {
			throw new BusinessException(CouponErrorCode.COUPON_ALREADY_ISSUING);
		}
		this.name = name;
		this.discountType = discountType;
		this.discountValue = discountValue;
		this.maxDiscountAmount = maxDiscountAmount;
		this.minOrderAmount = minOrderAmount;
		this.totalQuantity = totalQuantity;
		this.issueStartAt = issueStartAt;
		this.issueEndAt = issueEndAt;
		this.validStartAt = validStartAt;
		this.validEndAt = validEndAt;
		this.stackable = stackable;
	}

	// 할인 계산
	public long calculateDiscount(long amount) {
		// 1. 최소 주문 금액 검증
		if (!isMinOrderAmountMet(amount)) {
			throw new BusinessException(CouponErrorCode.COUPON_MIN_ORDER_AMOUNT_NOT_MET);
		}

		// 2. 할인 유형별 할인 금액 계산
		BigDecimal orderAmount = BigDecimal.valueOf(amount);
		BigDecimal discount = switch (discountType) {
			case AMOUNT -> discountValue;
			case RATE -> orderAmount.multiply(discountValue)
				.divide(BigDecimal.valueOf(100), 0, RoundingMode.DOWN);
		};

		// 3. 최대 할인 금액 (설정된 경우만)
		if (maxDiscountAmount != null) {
			discount = discount.min(maxDiscountAmount);
		}

		return discount.min(orderAmount).longValue();
	}

	public boolean isPlatformCoupon() {
		return issueType == CouponIssueType.PLATFORM;
	}

	public boolean isSellerCouponOf(Long brandId) {
		return issueType == CouponIssueType.SELLER && brandId.equals(this.brandId);
	}

	// 최소 주문 금액 이상인지 (같은 금액이면 충족)
	public boolean isMinOrderAmountMet(long amount) {
		return BigDecimal.valueOf(amount).compareTo(minOrderAmount) >= 0;
	}

	// 금액 비교 (DB에서 읽은 값은 소수 자릿수가 달라서 equals 대신 compareTo, 둘 다 null이면 같음)
	private boolean isSameAmount(BigDecimal amount, BigDecimal other) {
		if (amount == null || other == null) {
			return amount == other;
		}
		return amount.compareTo(other) == 0;
	}
}
