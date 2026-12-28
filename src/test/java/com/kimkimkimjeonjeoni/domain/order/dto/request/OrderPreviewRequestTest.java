package com.kimkimkimjeonjeoni.domain.order.dto.request;

import static org.assertj.core.api.Assertions.*;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

class OrderPreviewRequestTest {

	@Test
	@DisplayName("장바구니 상품 ID 목록에 null이 있으면 검증에 실패한다")
	void validate_nullCartItemId_fails() {
		assertThat(countViolations(Arrays.asList(1L, null))).isEqualTo(1);
	}

	@Test
	@DisplayName("장바구니 상품 ID 목록이 null이거나 비어 있으면 전체 조회로 허용한다")
	void validate_nullOrEmptyCartItemIds_passes() {
		assertThat(countViolations(null)).isZero();
		assertThat(countViolations(List.of())).isZero();
	}

	private int countViolations(List<Long> cartItemIds) {
		OrderPreviewRequest request = new OrderPreviewRequest();
		ReflectionTestUtils.setField(request, "cartItemIds", cartItemIds);
		try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
			return factory.getValidator().validate(request).size();
		}
	}
}
