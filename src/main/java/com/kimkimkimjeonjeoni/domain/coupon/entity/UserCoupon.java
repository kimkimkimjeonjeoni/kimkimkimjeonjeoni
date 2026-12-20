package com.kimkimkimjeonjeoni.domain.coupon.entity;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.coupon.enums.UserCouponStatus;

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
@Table(name = "user_coupons", uniqueConstraints = @UniqueConstraint(name = "uk_user_coupon", columnNames = {
	"user_id",
	"coupon_id"}), indexes = @Index(name = "idx_user_coupon_status", columnList = "user_id, status, expires_at"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserCoupon {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// 다른 도메인(user) → ID 참조
	@Column(nullable = false)
	private Long userId;

	// 같은 도메인(coupon) → LAZY 단방향
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "coupon_id", nullable = false)
	private Coupon coupon;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private UserCouponStatus status;

	@Column(nullable = false)
	private LocalDateTime issuedAt;

	// 쿠폰 유효기간 종료일(coupon.validEndAt) 복사
	@Column(nullable = false)
	private LocalDateTime expiresAt;

	private LocalDateTime usedAt;

	// 사용된 주문 (다른 도메인(order) → ID 참조)
	private Long orderId;

	@Builder(access = AccessLevel.PRIVATE)
	private UserCoupon(Long userId, Coupon coupon, UserCouponStatus status, LocalDateTime issuedAt,
		LocalDateTime expiresAt) {
		this.userId = userId;
		this.coupon = coupon;
		this.status = status;
		this.issuedAt = issuedAt;
		this.expiresAt = expiresAt;
	}

	public static UserCoupon create(Long userId, Coupon coupon, LocalDateTime issuedAt) {
		return UserCoupon.builder()
			.userId(userId)
			.coupon(coupon)
			.status(UserCouponStatus.UNUSED)
			.issuedAt(issuedAt)
			.expiresAt(coupon.getValidEndAt())
			.build();
	}
}
