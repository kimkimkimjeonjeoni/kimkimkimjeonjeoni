package com.kimkimkimjeonjeoni.domain.customer.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CustomerNicknameUpdateRequest {

	@NotBlank(message = "닉네임은 필수입니다.")
	@Pattern(regexp = "^[가-힣a-zA-Z]{1,8}$", message = "닉네임은 한글과 영문만 사용하여 8자 이하로 입력해야 합니다.")
	private String nickname;
}
