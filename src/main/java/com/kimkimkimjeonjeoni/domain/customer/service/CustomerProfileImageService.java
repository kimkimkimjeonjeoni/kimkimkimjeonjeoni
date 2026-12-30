package com.kimkimkimjeonjeoni.domain.customer.service;

import org.springframework.stereotype.Service;

import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerProfileImageUploadUrlRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerGetResponse;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.infra.s3.PresignedUpload;
import com.kimkimkimjeonjeoni.infra.s3.S3ImageClient;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@Service
@RequiredArgsConstructor
public class CustomerProfileImageService {

	private final CustomerService customerService;
	private final S3ImageClient s3ImageClient;

	// 프로필 사진 업로드 url 발급
	public PresignedUpload createProfileImageUploadUrl(AuthUser authUser,
		CustomerProfileImageUploadUrlRequest request) {

		// 1. 회원 검증
		Customer customer = customerService.findActiveCustomer(authUser.getId());

		// 2. 프로필 사진 url 발급
		PresignedUpload response = s3ImageClient.createUploadUrl("customer/" + customer.getId(),
			request.getContentType());

		return response;
	}
}
