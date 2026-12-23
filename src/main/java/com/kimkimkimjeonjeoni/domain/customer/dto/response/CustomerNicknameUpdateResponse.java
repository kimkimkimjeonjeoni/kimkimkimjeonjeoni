package com.kimkimkimjeonjeoni.domain.customer.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CustomerNicknameUpdateResponse {

	private final Long customerId;

	private final String nickname;

	private final LocalDateTime updatedAt;

	public static CustomerNicknameUpdateResponse from(Customer customer) {
		return new CustomerNicknameUpdateResponse(
			customer.getId(),
			customer.getNickname(),
			customer.getUpdatedAt());
	}

}
