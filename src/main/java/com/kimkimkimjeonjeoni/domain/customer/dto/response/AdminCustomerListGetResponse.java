package com.kimkimkimjeonjeoni.domain.customer.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.enums.CustomerStatus;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AdminCustomerListGetResponse {

	private final Long customerId;
	private final String loginId;
	private final String nickname;
	private final GradeName grade;
	private final CustomerStatus status;
	private final LocalDateTime createdAt;
	private final LocalDateTime deletedAt;

	public static AdminCustomerListGetResponse from(Customer customer) {

		return new AdminCustomerListGetResponse(
			customer.getId(),
			customer.getLoginId(),
			customer.getNickname(),
			customer.getGrade(),
			customer.getStatus(),
			customer.getCreatedAt(),
			customer.getDeletedAt());
	}
}
