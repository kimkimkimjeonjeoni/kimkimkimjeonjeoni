package com.kimkimkimjeonjeoni.domain.customer.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.enums.CustomerStatus;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AdminCustomerGetResponse {

	private final Long customerId;
	private final String loginId;
	private final String nickname;
	private final String email;
	private final String phone;
	private final String profileImageUrl;
	private final GradeName grade;
	private final CustomerStatus status;
	private final String address;
	private final Long totalPurchaseAmount;
	private final LocalDateTime createdAt;
	private final LocalDateTime deletedAt;

	public static AdminCustomerGetResponse from(Customer customer) {

		return new AdminCustomerGetResponse(
			customer.getId(),
			customer.getLoginId(),
			customer.getNickname(),
			customer.getEmail(),
			customer.getPhone(),
			customer.getProfileImageUrl(),
			customer.getGrade(),
			customer.getStatus(),
			customer.getAddress(),
			customer.getTotalPurchaseAmount(),
			customer.getCreatedAt(),
			customer.getDeletedAt());
	}
}
