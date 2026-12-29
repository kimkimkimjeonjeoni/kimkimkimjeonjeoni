package com.kimkimkimjeonjeoni.domain.customer.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CustomerAddressUpdateRequest {

	@NotBlank(message = "배송지 입력은 필수입니다.")
	@Size(max = 255, message = "주소는 255자 이하여야 합니다.")
	private String address;
}
