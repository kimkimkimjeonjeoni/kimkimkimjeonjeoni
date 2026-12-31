package com.kimkimkimjeonjeoni.domain.customer.dto.response;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.enums.CustomerStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AdminCustomerStatusUpdateResponse {

	private final Long customerId;

	private final String loginId;

	private final CustomerStatus status;

	public static AdminCustomerStatusUpdateResponse from(Customer customer) {
		return new AdminCustomerStatusUpdateResponse(
			customer.getId(),
			customer.getLoginId(),
			customer.getStatus());
	}
}
