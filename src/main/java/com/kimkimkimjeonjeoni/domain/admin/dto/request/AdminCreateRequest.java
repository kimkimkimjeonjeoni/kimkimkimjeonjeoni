package com.kimkimkimjeonjeoni.domain.admin.dto.request;

import com.kimkimkimjeonjeoni.common.enums.AdminRole;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class AdminCreateRequest {

	private static final String PASSWORD_PATTERN = "^(?=.*[A-Za-z])(?=.*\\d)[\\x21-\\x7E]*$";

	@NotBlank(message = "아이디는 필수입니다.")
	@Pattern(regexp = "^[a-z0-9]{4,15}$", message = "아이디는 영문 소문자와 숫자만 사용하여 4자 이상 15자 이하로 입력해야 합니다.")
	private String loginId;

	@NotBlank(message = "비밀번호는 필수입니다.")
	@Size(min = 8, max = 64, message = "비밀번호는 8자 이상 64자 이하여야 합니다.")
	@Pattern(regexp = PASSWORD_PATTERN, message = "비밀번호는 영문과 숫자를 모두 포함해야 하며, 한글과 공백은 사용할 수 없습니다.")
	private String password;

	@NotBlank(message = "관리자 이름은 필수입니다.")
	@Pattern(regexp = "^[가-힣a-zA-Z]{2,20}$", message = "관리자 이름은 한글과 영문만 사용하여 2자 이상 20자 이하로 입력해야 합니다.")
	private String name;

	@NotBlank(message = "이메일은 필수입니다.")
	@Email(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$", message = "올바른 이메일 형식이 아닙니다.")
	@Size(max = 255, message = "이메일은 255자 이하여야 합니다.")
	private String email;

	@NotBlank(message = "전화번호는 필수입니다.")
	@Pattern(regexp = "^010-\\d{4}-\\d{4}$", message = "전화번호는 010-1234-5678 형식으로 입력해야 합니다.")
	private String phone;

	@NotNull(message = "관리자 권한은 필수입니다.")
	private AdminRole adminRole;

}
