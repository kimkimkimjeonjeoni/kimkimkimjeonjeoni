package com.kimkimkimjeonjeoni.domain.customer.dto.info;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CustomerOrderInfo {
	private final Long customerId;
	private final String nickname;
	private final String email;
	private final String phone;
	private final String address;

	public static CustomerOrderInfo from(Customer customer) {
		return new CustomerOrderInfo(
			customer.getId(),
			customer.getNickname(),
			customer.getEmail(),
			customer.getPhone(),
			customer.getAddress());
	}
}
