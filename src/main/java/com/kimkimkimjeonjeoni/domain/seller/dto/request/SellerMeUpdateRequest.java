package com.kimkimkimjeonjeoni.domain.seller.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 보낸 필드만 수정한다 (null은 그대로 둠). 형식 규칙은 셀러 회원가입(SellerSignupRequest)과 같다
@Getter
@NoArgsConstructor
public class SellerMeUpdateRequest {

	private static final String NOT_BLANK = "^(?!\\s*$).+";

	@Email(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$", message = "올바른 이메일 형식이 아닙니다.")
	@Size(max = 100, message = "이메일은 100자 이하여야 합니다.")
	private String email;

	@Pattern(regexp = NOT_BLANK, message = "대표자명은 공백일 수 없습니다.")
	@Size(max = 30, message = "대표자명은 30자 이하여야 합니다.")
	private String ownerName;

	@Pattern(regexp = "^010-\\d{4}-\\d{4}$", message = "대표자 연락처는 010-1234-5678 형식으로 입력해야 합니다.")
	private String ownerPhone;

	@Pattern(regexp = NOT_BLANK, message = "사업장 주소는 공백일 수 없습니다.")
	@Size(max = 255, message = "사업장 주소는 255자 이하여야 합니다.")
	private String businessAddress;
}
