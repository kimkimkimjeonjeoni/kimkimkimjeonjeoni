package com.kimkimkimjeonjeoni.domain.customer.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.UpdateTimestamp;

import com.kimkimkimjeonjeoni.domain.customer.enums.CustomerStatus;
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

@Getter
@Entity
@DynamicUpdate
@Table(name = "customers")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Customer {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 15, updatable = false)
	private String loginId;

	@Column(nullable = false)
	private String password;

	@Column(nullable = false, length = 10)
	private String nickname;

	@Column(nullable = false, unique = true)
	private String email;

	@Column(nullable = false, length = 13)
	private String phone;

	// 기본 배송지
	private String address;

	@Column(length = 500)
	private String profileImageUrl;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private GradeName grade;

	// 누적 구매 실적 (원)
	@Column(nullable = false)
	private long totalPurchaseAmount;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private CustomerStatus status;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(nullable = false)
	private LocalDateTime updatedAt;

	private LocalDateTime deletedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Customer(String loginId, String password, String nickname, String email, String phone, String address,
		String profileImageUrl, GradeName grade, long totalPurchaseAmount, CustomerStatus status) {
		this.loginId = loginId;
		this.password = password;
		this.nickname = nickname;
		this.email = email;
		this.phone = phone;
		this.address = address;
		this.profileImageUrl = profileImageUrl;
		this.grade = grade;
		this.totalPurchaseAmount = totalPurchaseAmount;
		this.status = status;
	}

	public static Customer create(String loginId, String password, String nickname, String email, String phone,
		String address) {
		return Customer.builder()
			.loginId(loginId)
			.password(password)
			.nickname(nickname)
			.email(email)
			.phone(phone)
			.address(address)
			.grade(GradeName.WELCOME)
			.totalPurchaseAmount(0L)
			.status(CustomerStatus.ACTIVE)
			.build();
	}

	public void updateNickname(String nickname) {
		this.nickname = nickname;
	}

	public void updatePassword(String newPassword) {
		this.password = newPassword;
	}

	public void remove() {
		this.deletedAt = LocalDateTime.now();
	}

	public void updateStatus(CustomerStatus status) {
		this.status = status;
	}

	public void updateAddress(String newAddress) {
		this.address = newAddress;
	}

	public void addPurchaseAmount(long amount) {
		this.totalPurchaseAmount += amount;
	}

	public void updateProfileImageUrl(String newUrl) {
		this.profileImageUrl = newUrl;
	}
}
