package com.kimkimkimjeonjeoni.domain.seller.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class SellerSuspendRequest {

	@NotBlank(message = "정지 사유는 필수입니다.")
	@Size(max = 255, message = "정지 사유는 255자 이하여야 합니다.")
	private String reason;
}
