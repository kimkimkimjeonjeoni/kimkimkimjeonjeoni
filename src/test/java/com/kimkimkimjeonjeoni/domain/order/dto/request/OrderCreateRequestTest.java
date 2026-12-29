package com.kimkimkimjeonjeoni.domain.order.dto.request;

import static org.assertj.core.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

class OrderCreateRequestTest {

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {"", "  ", "010-1234-5678"})
	@DisplayName("수령인 전화번호가 비어 있거나 형식에 맞으면 허용한다")
	void validate_blankOrValidPhone_passes(String receiverPhone) {
		assertThat(countViolations(receiverPhone)).isZero();
	}

	@ParameterizedTest
	@ValueSource(strings = {"01012345678", "010-1234-567", " 010-1234-5678"})
	@DisplayName("수령인 전화번호가 형식에 맞지 않으면 검증에 실패한다")
	void validate_malformedPhone_fails(String receiverPhone) {
		assertThat(countViolations(receiverPhone)).isEqualTo(1);
	}

	@Test
	@DisplayName("요청 해시는 상품 순서와 상관없이 같고, 내용이 바뀌면 달라진다")
	void createHash_dependsOnContentOnly() {
		String hash = createRequest(List.of(1L, 2L), "서울시").createHash();

		assertThat(createRequest(List.of(2L, 1L), "서울시").createHash()).isEqualTo(hash);
		assertThat(createRequest(List.of(1L), "서울시").createHash()).isNotEqualTo(hash);
		assertThat(createRequest(List.of(1L, 2L), "부산시").createHash()).isNotEqualTo(hash);
	}

	private OrderCreateRequest createRequest(List<Long> cartItemIds, String deliveryAddress) {
		OrderCreateRequest request = new OrderCreateRequest();
		ReflectionTestUtils.setField(request, "cartItemIds", cartItemIds);
		ReflectionTestUtils.setField(request, "expectedPaymentAmount", 1_000L);
		ReflectionTestUtils.setField(request, "deliveryAddress", deliveryAddress);
		return request;
	}

	private int countViolations(String receiverPhone) {
		OrderCreateRequest request = new OrderCreateRequest();
		ReflectionTestUtils.setField(request, "cartItemIds", List.of(1L));
		ReflectionTestUtils.setField(request, "expectedPaymentAmount", 1_000L);
		ReflectionTestUtils.setField(request, "receiverPhone", receiverPhone);
		try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
			return factory.getValidator().validate(request).size();
		}
	}
}
