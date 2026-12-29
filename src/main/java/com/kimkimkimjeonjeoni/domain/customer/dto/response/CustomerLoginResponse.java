package com.kimkimkimjeonjeoni.domain.customer.dto.response;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CustomerLoginResponse {

	// 속성
	private final String accessToken;
	private final String refreshToken;
	private final Long customerId;
	private final String nickname;
	private final GradeName grade;

	// 생성자

	// 기능
	public static CustomerLoginResponse from(Customer customer, String accessToken, String refreshToken) {
		return new CustomerLoginResponse(
			accessToken,
			refreshToken,
			customer.getId(),
			customer.getNickname(),
			customer.getGrade());

	}
}
