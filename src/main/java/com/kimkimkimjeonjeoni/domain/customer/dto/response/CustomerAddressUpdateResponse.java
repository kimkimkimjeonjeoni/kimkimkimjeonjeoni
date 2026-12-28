package com.kimkimkimjeonjeoni.domain.customer.dto.response;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CustomerAddressUpdateResponse {

	private final Long customerId;

	private final String address;

	public static CustomerAddressUpdateResponse from(Customer customer) {
		return new CustomerAddressUpdateResponse(
			customer.getId(),
			customer.getAddress());
	}

}
