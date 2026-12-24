package com.kimkimkimjeonjeoni.domain.seller.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 아이디, 비밀번호, 이메일, 연락처 규칙은 고객 회원가입(CustomerSignupRequest)과 같다
@Getter
@NoArgsConstructor
public class SellerSignupRequest {

	private static final String PASSWORD_PATTERN = "^(?=.*[A-Za-z])(?=.*\\d)[\\x21-\\x7E]*$";

	@NotBlank(message = "아이디는 필수입니다.")
	@Pattern(regexp = "^[a-z0-9]{4,15}$", message = "아이디는 영문 소문자와 숫자만 사용하여 4자 이상 15자 이하로 입력해야 합니다.")
	private String loginId;

	@NotBlank(message = "비밀번호는 필수입니다.")
	@Size(min = 8, max = 64, message = "비밀번호는 8자 이상 64자 이하여야 합니다.")
	@Pattern(regexp = PASSWORD_PATTERN, message = "비밀번호는 영문과 숫자를 모두 포함해야 하며, 한글과 공백은 사용할 수 없습니다.")
	private String password;

	@NotBlank(message = "이메일은 필수입니다.")
	@Email(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$", message = "올바른 이메일 형식이 아닙니다.")
	@Size(max = 100, message = "이메일은 100자 이하여야 합니다.")
	private String email;

	@NotBlank(message = "사업자번호는 필수입니다.")
	@Pattern(regexp = "^\\d{3}-\\d{2}-\\d{5}$", message = "사업자번호는 123-45-67890 형식으로 입력해야 합니다.")
	private String businessNumber;

	@NotBlank(message = "대표자명은 필수입니다.")
	@Size(max = 30, message = "대표자명은 30자 이하여야 합니다.")
	private String ownerName;

	@NotBlank(message = "대표자 연락처는 필수입니다.")
	@Pattern(regexp = "^010-\\d{4}-\\d{4}$", message = "대표자 연락처는 010-1234-5678 형식으로 입력해야 합니다.")
	private String ownerPhone;

	@NotBlank(message = "사업장 주소는 필수입니다.")
	@Size(max = 255, message = "사업장 주소는 255자 이하여야 합니다.")
	private String businessAddress;
}
