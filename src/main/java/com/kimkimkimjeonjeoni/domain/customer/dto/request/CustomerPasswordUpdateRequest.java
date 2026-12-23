package com.kimkimkimjeonjeoni.domain.customer.dto.request;

import static com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerSignupRequest.*;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CustomerPasswordUpdateRequest {

	private static final String PASSWORD_PATTERN = "^(?=.*[A-Za-z])(?=.*\\d)[\\x21-\\x7E]*$";

	@NotBlank
	private String currentPassword;

	@NotBlank(message = "비밀번호는 필수입니다.")
	@Size(min = 8, max = 64, message = "비밀번호는 8자 이상 64자 이하여야 합니다.")
	@Pattern(regexp = PASSWORD_PATTERN, message = "비밀번호는 영문과 숫자를 모두 포함해야 하며, 한글과 공백은 사용할 수 없습니다.")
	private String newPassword;

}
