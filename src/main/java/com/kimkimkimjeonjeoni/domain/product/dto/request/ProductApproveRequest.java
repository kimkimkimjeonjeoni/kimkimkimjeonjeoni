package com.kimkimkimjeonjeoni.domain.product.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ProductApproveRequest {

	// 관리자가 심사 화면에서 본 상품 내용의 버전, 현재 버전과 다르면 409로 응답한다
	@NotNull(message = "상품 내용 버전은 필수입니다.")
	private Integer contentVersion;
}
