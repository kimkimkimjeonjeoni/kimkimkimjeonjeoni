package com.kimkimkimjeonjeoni.domain.customer.dto.response;

import com.kimkimkimjeonjeoni.infra.s3.PresignedUpload;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class CustomerProfileImageUploadUrlResponse {
	private final String uploadUrl;
	private final String key;

	public static CustomerProfileImageUploadUrlResponse from(PresignedUpload presignedUpload) {
		return new CustomerProfileImageUploadUrlResponse(presignedUpload.getUploadUrl(), presignedUpload.getKey());
	}
}
