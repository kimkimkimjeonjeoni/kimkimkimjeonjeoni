package com.kimkimkimjeonjeoni.domain.seller.entity;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;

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

@Entity
@Table(name = "sellers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Seller {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 30)
	private String loginId;

	// BCrypt 암호화된 값
	@Column(nullable = false)
	private String password;

	@Column(nullable = false, unique = true, length = 100)
	private String email;

	// 마켓 = 브랜드 (1:1), 다른 도메인(brand) → ID 참조
	@Column(nullable = false, unique = true)
	private Long brandId;

	// 사업자번호 (응답에 노출하지 않음)
	@Column(nullable = false, unique = true, length = 20)
	private String businessNumber;

	@Column(nullable = false, length = 30)
	private String ownerName;

	// 비밀번호 찾기에 사용
	@Column(nullable = false, length = 20)
	private String ownerPhone;

	@Column(nullable = false)
	private String businessAddress;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private SellerStatus status;

	private String rejectReason;

	private LocalDateTime approvedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Seller(String loginId, String password, String email, Long brandId, String businessNumber,
		String ownerName, String ownerPhone, String businessAddress, SellerStatus status) {
		this.loginId = loginId;
		this.password = password;
		this.email = email;
		this.brandId = brandId;
		this.businessNumber = businessNumber;
		this.ownerName = ownerName;
		this.ownerPhone = ownerPhone;
		this.businessAddress = businessAddress;
		this.status = status;
	}

	// 가입 직후에는 승인 대기(PENDING)
	public static Seller create(String loginId, String encodedPassword, String email, Long brandId,
		String businessNumber, String ownerName, String ownerPhone, String businessAddress) {
		return Seller.builder()
			.loginId(loginId)
			.password(encodedPassword)
			.email(email)
			.brandId(brandId)
			.businessNumber(businessNumber)
			.ownerName(ownerName)
			.ownerPhone(ownerPhone)
			.businessAddress(businessAddress)
			.status(SellerStatus.PENDING)
			.build();
	}
}
