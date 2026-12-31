package com.kimkimkimjeonjeoni.domain.seller.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 비밀번호 찾기 본인 확인: 세 값이 모두 일치해야 한다
@Getter
@NoArgsConstructor
public class SellerPasswordVerifyRequest {

	@NotBlank(message = "사업자번호는 필수입니다.")
	private String businessNumber;

	@NotBlank(message = "아이디는 필수입니다.")
	private String loginId;

	@NotBlank(message = "대표자 연락처는 필수입니다.")
	private String ownerPhone;
}
