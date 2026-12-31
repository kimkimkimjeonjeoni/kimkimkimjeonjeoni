package com.kimkimkimjeonjeoni.domain.customer.entity;

import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 등급 정책. 등급별 기준 금액과 매달 지급할 쿠폰을 저장한다.
 *
 * 등급마다 한 줄씩 총 3줄(WELCOME, SILVER, GOLD)만 저장한다.
 * 회원의 현재 등급은 Customer.grade에 저장하고, 이 테이블은 등급을 계산하거나 조회할 때 읽는다.
 */
@Getter
@Entity
@Table(name = "grades")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Grade {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, unique = true, length = 20)
	private GradeName name; // 웰컴, 실버, 골드

	@Column(nullable = false)
	private Long minAmount; // 등급 기준 금액

	@Column(nullable = false, length = 50)
	private String couponName; // 쿠폰 이름

	private Long couponPolicyId; // 마지막으로 지급한 쿠폰 id

	@Builder(access = AccessLevel.PRIVATE)
	private Grade(GradeName name, long minAmount, String couponName) {
		this.name = name;
		this.minAmount = minAmount;
		this.couponName = couponName;
	}

	public static Grade create(GradeName name, long minAmount, String couponName) {
		return Grade.builder()
			.name(name)
			.minAmount(minAmount)
			.couponName(couponName)
			.build();
	}

	public void assignCoupon(Long couponId) {
		this.couponPolicyId = couponId;
	}
}
