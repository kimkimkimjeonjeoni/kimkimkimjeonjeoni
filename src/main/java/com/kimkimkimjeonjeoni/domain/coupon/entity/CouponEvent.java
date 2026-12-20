package com.kimkimkimjeonjeoni.domain.coupon.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "coupon_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CouponEvent {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// 같은 도메인(coupon) → LAZY 단방향, coupon_id UNIQUE로 쿠폰 1개당 이벤트 1개
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "coupon_id", nullable = false, unique = true)
	private Coupon coupon;

	@Column(nullable = false, length = 50)
	private String name;

	@Column(nullable = false)
	private LocalDateTime openAt;

	// 다른 도메인(admin) → ID 참조
	@Column(nullable = false)
	private Long createdByAdminId;

	@Builder(access = AccessLevel.PRIVATE)
	private CouponEvent(Coupon coupon, String name, LocalDateTime openAt, Long createdByAdminId) {
		this.coupon = coupon;
		this.name = name;
		this.openAt = openAt;
		this.createdByAdminId = createdByAdminId;
	}

	public static CouponEvent create(Coupon coupon, String name, LocalDateTime openAt, Long createdByAdminId) {
		return CouponEvent.builder()
			.coupon(coupon)
			.name(name)
			.openAt(openAt)
			.createdByAdminId(createdByAdminId)
			.build();
	}
}
