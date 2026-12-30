package com.kimkimkimjeonjeoni.domain.customer.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.enums.CustomerStatus;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CustomerGetResponse {

	private final Long customerId;

	private final String loginId;

	private final String nickname;

	private final String email;

	private final String phone;

	private final String address;

	private final String profileImageUrl;

	private final GradeName gradeName;

	private final long totalPurchaseAmount;

	private final CustomerStatus status;

	private final LocalDateTime createdAt;

	public static CustomerGetResponse from(Customer customer) {
		return new CustomerGetResponse(
			customer.getId(),
			customer.getLoginId(),
			customer.getNickname(),
			customer.getEmail(),
			customer.getPhone(),
			customer.getAddress(),
			customer.getProfileImageUrl(),
			customer.getGrade(),
			customer.getTotalPurchaseAmount(),
			customer.getStatus(),
			customer.getCreatedAt()
		);
	}

}
