package com.kimkimkimjeonjeoni.domain.seller.dto.request;

import com.kimkimkimjeonjeoni.common.util.PasswordPolicy;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class SellerPasswordUpdateRequest {

	@NotBlank(message = "재설정 토큰은 필수입니다.")
	private String resetToken;

	@NotBlank(message = "비밀번호는 필수입니다.")
	@Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_LENGTH, message = PasswordPolicy.LENGTH_MESSAGE)
	@Pattern(regexp = PasswordPolicy.PATTERN, message = PasswordPolicy.PATTERN_MESSAGE)
	private String newPassword;
}
