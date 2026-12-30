package com.kimkimkimjeonjeoni.domain.customer.dto.response;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class CustomerProfileImageUpdateResponse {

	private final String profileImageUrl;

	public static CustomerProfileImageUpdateResponse from(String newUrl) {
		return new CustomerProfileImageUpdateResponse(
			newUrl
		);
	}
}
