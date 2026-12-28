package com.kimkimkimjeonjeoni.domain.coupon.entity;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CustomerCouponStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "customer_coupons", uniqueConstraints = @UniqueConstraint(name = "uk_customer_coupon", columnNames = {
	"customer_id",
	"coupon_id"}), indexes = @Index(name = "idx_customer_coupon_status", columnList = "customer_id,status,expires_at"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CustomerCoupon {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// 다른 도메인(user) → ID 참조
	@Column(nullable = false)
	private Long customerId;

	// 같은 도메인(coupon) → LAZY 단방향
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "coupon_id", nullable = false)
	private Coupon coupon;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private CustomerCouponStatus status;

	@Column(nullable = false)
	private LocalDateTime issuedAt;

	// 쿠폰 유효기간 종료일(coupon.validEndAt) 복사
	@Column(nullable = false)
	private LocalDateTime expiresAt;

	private LocalDateTime usedAt;

	// 사용된 주문 (다른 도메인(order) → ID 참조)
	private Long orderId;

	@Builder(access = AccessLevel.PRIVATE)
	private CustomerCoupon(Long customerId, Coupon coupon, CustomerCouponStatus status, LocalDateTime issuedAt,
		LocalDateTime expiresAt) {
		this.customerId = customerId;
		this.coupon = coupon;
		this.status = status;
		this.issuedAt = issuedAt;
		this.expiresAt = expiresAt;
	}

	public static CustomerCoupon create(Long customerId, Coupon coupon, LocalDateTime issuedAt) {
		return CustomerCoupon.builder()
			.customerId(customerId)
			.coupon(coupon)
			.status(CustomerCouponStatus.UNUSED)
			.issuedAt(issuedAt)
			.expiresAt(coupon.getValidEndAt())
			.build();
	}

	// 주문에 사용 (UNUSED → USED)
	public void use(Long orderId, LocalDateTime now) {
		validateUsable(now);
		this.status = CustomerCouponStatus.USED;
		this.orderId = orderId;
		this.usedAt = now;
	}

	// 주문 취소, 환불 시 복구 (USED → UNUSED, 유효기간이 지났으면 EXPIRED)
	public void restore(LocalDateTime now) {
		if (status != CustomerCouponStatus.USED) {
			return;
		}
		this.status = now.isAfter(expiresAt) ? CustomerCouponStatus.EXPIRED : CustomerCouponStatus.UNUSED;
		this.orderId = null;
		this.usedAt = null;
	}

	// 유효기간 만료 (UNUSED → EXPIRED)
	public void expire() {
		if (status == CustomerCouponStatus.UNUSED) {
			this.status = CustomerCouponStatus.EXPIRED;
		}
	}

	// 사용 가능 여부
	public boolean isUsable(LocalDateTime now) {
		return status == CustomerCouponStatus.UNUSED
			&& !now.isAfter(expiresAt)
			&& !now.isBefore(coupon.getValidStartAt());
	}

	// 사용 가능 여부 검증
	public void validateUsable(LocalDateTime now) {
		if (status == CustomerCouponStatus.USED) {
			throw new BusinessException(CouponErrorCode.COUPON_ALREADY_USED);
		}
		if (status == CustomerCouponStatus.EXPIRED || now.isAfter(expiresAt)) {
			throw new BusinessException(CouponErrorCode.COUPON_EXPIRED);
		}
		if (now.isBefore(coupon.getValidStartAt())) {
			throw new BusinessException(CouponErrorCode.COUPON_NOT_YET_VALID);
		}
	}
}
