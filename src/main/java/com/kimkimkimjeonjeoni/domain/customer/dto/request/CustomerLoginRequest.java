package com.kimkimkimjeonjeoni.domain.customer.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CustomerLoginRequest {

	// 속성
	// DB가 같은 계정으로 보는 변형(악센트, 뒤 공백)으로 시도 횟수 제한을 우회하지 못하게 형식을 제한
	@NotBlank
	@Size(max = 15)
	@Pattern(regexp = "^[A-Za-z0-9]+$")
	private String loginId;

	@NotBlank
	@Size(max = 255)
	private String password;
}
