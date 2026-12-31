package com.kimkimkimjeonjeoni.domain.seller.entity;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.SellerErrorCode;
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

	private String suspendReason;

	private LocalDateTime approvedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Seller(String loginId, String password, String email, String businessNumber, String ownerName,
		String ownerPhone, String businessAddress, SellerStatus status) {
		this.loginId = loginId;
		this.password = password;
		this.email = email;
		this.businessNumber = businessNumber;
		this.ownerName = ownerName;
		this.ownerPhone = ownerPhone;
		this.businessAddress = businessAddress;
		this.status = status;
	}

	// 가입 직후에는 승인 대기(PENDING)
	public static Seller create(String loginId, String encodedPassword, String email, String businessNumber,
		String ownerName, String ownerPhone, String businessAddress) {
		return Seller.builder()
			.loginId(loginId)
			.password(encodedPassword)
			.email(email)
			.businessNumber(businessNumber)
			.ownerName(ownerName)
			.ownerPhone(ownerPhone)
			.businessAddress(businessAddress)
			.status(SellerStatus.PENDING)
			.build();
	}

	// 입점 승인 (PENDING → APPROVED)
	public void approve(LocalDateTime now) {
		validatePending();
		this.status = SellerStatus.APPROVED;
		this.approvedAt = now;
	}

	// 입점 반려 (PENDING → REJECTED)
	public void reject(String reason) {
		validatePending();
		this.status = SellerStatus.REJECTED;
		this.rejectReason = reason;
	}

	// 셀러 정지 (APPROVED → SUSPENDED)
	public void suspend(String reason) {
		if (status != SellerStatus.APPROVED) {
			throw new BusinessException(SellerErrorCode.SELLER_NOT_APPROVED);
		}
		this.status = SellerStatus.SUSPENDED;
		this.suspendReason = reason;
	}

	// 비밀번호 변경 (암호화된 값을 받는다)
	public void updatePassword(String encodedPassword) {
		this.password = encodedPassword;
	}

	// 내 정보 수정: null이 아닌 값만 바꾼다
	public void updateInfo(String email, String ownerName, String ownerPhone, String businessAddress) {
		if (email != null) {
			this.email = email;
		}
		if (ownerName != null) {
			this.ownerName = ownerName;
		}
		if (ownerPhone != null) {
			this.ownerPhone = ownerPhone;
		}
		if (businessAddress != null) {
			this.businessAddress = businessAddress;
		}
	}

	// 승인 대기 상태에서만 심사할 수 있다
	private void validatePending() {
		if (status != SellerStatus.PENDING) {
			throw new BusinessException(SellerErrorCode.SELLER_NOT_PENDING);
		}
	}

	// 셀러 정지 해제 (SUSPENDED → APPROVED), 정지 사유는 지운다
	public void unsuspend() {
		if (status != SellerStatus.SUSPENDED) {
			throw new BusinessException(SellerErrorCode.SELLER_NOT_SUSPENDED);
		}
		this.status = SellerStatus.APPROVED;
		this.suspendReason = null;
	}
}
