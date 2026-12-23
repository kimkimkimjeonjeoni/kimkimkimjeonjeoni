package com.kimkimkimjeonjeoni.domain.customer.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CustomerSignupResponse {

	// 속성
	private final Long customerId;

	private final String loginId;

	private final String nickname;

	private final GradeName grade;

	private final LocalDateTime createdAt;

	// 생성자

	// 기능
	public static CustomerSignupResponse from(Customer customer) {
		return new CustomerSignupResponse(
			customer.getId(),
			customer.getLoginId(),
			customer.getNickname(),
			customer.getGrade(),
			customer.getCreatedAt());
	}

}
