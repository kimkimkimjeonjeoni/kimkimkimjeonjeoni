package com.kimkimkimjeonjeoni.domain.customer.dto.request;

import com.kimkimkimjeonjeoni.domain.customer.enums.CustomerStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class AdminCustomerStatusUpdateRequest {

	@NotNull(message = "상태값은 필수입니다.")
	private CustomerStatus status;
}
