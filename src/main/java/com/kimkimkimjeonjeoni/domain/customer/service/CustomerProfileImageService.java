package com.kimkimkimjeonjeoni.domain.customer.service;

import org.springframework.stereotype.Service;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerProfileImageUpdateRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerProfileImageUploadUrlRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerProfileImageUpdateResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerProfileImageUploadUrlResponse;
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
	public CustomerProfileImageUploadUrlResponse createProfileImageUploadUrl(AuthUser authUser,
		CustomerProfileImageUploadUrlRequest request) {

		// 1. 회원 검증
		Customer customer = customerService.findActiveCustomer(authUser.getId());

		// 2. 프로필 사진 url 발급
		PresignedUpload presignedUpload = s3ImageClient.createUploadUrl("customer/" + customer.getId(),
			request.getContentType(), request.getContentLength());

		// 3. dto 변환
		CustomerProfileImageUploadUrlResponse response = CustomerProfileImageUploadUrlResponse.from(presignedUpload);

		return response;
	}

	public CustomerProfileImageUpdateResponse updateProfileImage(AuthUser authUser,
		CustomerProfileImageUpdateRequest request) {

		// 1. 키 값 검증
		String newUrl = s3ImageClient.confirmUpload("customer/" + authUser.getId(), request.getKey());

		// 2. 프로필 사진 변경 메서드 수행 (트랜잭션)
		String oldUrl;
		try {
			oldUrl = customerService.updateProfileImageUrl(authUser.getId(), newUrl);
		} catch (BusinessException e) {
			s3ImageClient.remove(newUrl); // db 저장 실패 시 복사본 삭제 처리
			throw e;
		}

		// 3. 기존 프로필 사진 url 제거(같은 key 2번 보내면 프로필 사진 삭제되는 것을 방지)
		if (!newUrl.equals(oldUrl)) {
			s3ImageClient.remove(oldUrl);
		}

		// 4. dto 반환
		return CustomerProfileImageUpdateResponse.from(newUrl);
	}
}
