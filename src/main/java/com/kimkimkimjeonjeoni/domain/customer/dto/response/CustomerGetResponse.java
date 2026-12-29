package com.kimkimkimjeonjeoni.domain.customer.dto.response;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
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

	private final String profileImageUrl;

	private final GradeName gradeName;

	public static CustomerGetResponse from(Customer customer) {
		return new CustomerGetResponse(
			customer.getId(),
			customer.getLoginId(),
			customer.getNickname(),
			customer.getProfileImageUrl(),
			customer.getGrade());
	}

}
