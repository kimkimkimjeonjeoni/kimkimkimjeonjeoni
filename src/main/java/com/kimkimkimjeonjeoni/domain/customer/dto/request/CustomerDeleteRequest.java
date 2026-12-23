package com.kimkimkimjeonjeoni.domain.customer.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CustomerDeleteRequest {

	@NotBlank
	private String password;
}
