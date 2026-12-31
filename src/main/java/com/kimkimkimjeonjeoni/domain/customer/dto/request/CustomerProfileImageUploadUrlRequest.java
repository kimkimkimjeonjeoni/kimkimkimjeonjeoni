package com.kimkimkimjeonjeoni.domain.customer.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CustomerProfileImageUploadUrlRequest {

	@NotBlank
	private String contentType;

	@NotNull
	private Long contentLength; // 파일 크기 (바이트)
}
