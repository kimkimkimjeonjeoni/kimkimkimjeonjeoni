package com.kimkimkimjeonjeoni.infra.portone.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayCancelInfo;
import com.kimkimkimjeonjeoni.infra.portone.config.PortOneProperties;

class PortOneClientTest {

	@ParameterizedTest
	@CsvSource({"IDEMPOTENCY_OUTSTANDING_REQUEST, 3, REQUESTED", "PAYMENT_ALREADY_CANCELLED, 1, FAILED"})
	@DisplayName("취소 409 응답은 처리 중일 때만 같은 멱등성 키로 재시도하고, 끝까지 처리 중이면 거절이 아니라 미확인으로 남긴다")
	void cancelPayment_conflict(String errorType, int expectedRequests, String expectedStatus) {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://portone.test");
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		server.expect(ExpectedCount.times(expectedRequests), header("Idempotency-Key", "\"cancel-key\""))
			.andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
				.body("{\"type\":\"" + errorType + "\"}"));
		PortOneClient client = new PortOneClient(builder.build(),
			new PortOneProperties("test", "test", "test", "test"));

		PaymentGatewayCancelInfo result = client.cancelPayment("payment-id", 1_000L, 1_000L, "사유", "cancel-key");

		assertThat(result.getStatus()).isEqualTo(expectedStatus);
		assertThat(result.isAccepted()).isFalse();
		server.verify();
	}
}
