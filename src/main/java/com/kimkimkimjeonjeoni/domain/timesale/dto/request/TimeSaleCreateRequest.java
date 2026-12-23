package com.kimkimkimjeonjeoni.domain.timesale.dto.request;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class TimeSaleCreateRequest {

	@Size(max = 50, message = "타임세일 이름은 50자 이하입니다.")
	private String name;

	@NotNull(message = "시작 시각은 필수입니다.")
	private LocalDateTime startAt;

	@NotNull(message = "종료 시각은 필수입니다.")
	private LocalDateTime endAt;

	@NotEmpty(message = "타임세일 상품은 1개 이상이어야 합니다.")
	@Valid
	private List<@NotNull(message = "타임세일 상품 정보는 비어 있을 수 없습니다.") TimeSaleProductCreateRequest> products;
}
