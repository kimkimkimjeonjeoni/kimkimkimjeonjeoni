package com.kimkimkimjeonjeoni.infra.portone.client;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGateway;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayCancelInfo;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayInfo;
import com.kimkimkimjeonjeoni.infra.portone.config.PortOneProperties;
import com.kimkimkimjeonjeoni.infra.portone.dto.PortOneCancelRequest;
import com.kimkimkimjeonjeoni.infra.portone.dto.PortOneCancelResponse;
import com.kimkimkimjeonjeoni.infra.portone.dto.PortOnePaymentResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class PortOneClient implements PaymentGateway {

	private static final String METHOD_PREFIX = "PaymentMethod";
	private static final String CANCEL_STATUS_FAILED = "FAILED";
	private static final String CANCEL_STATUS_REQUESTED = "REQUESTED";
	private static final int MAX_CANCEL_ATTEMPTS = 3;
	private static final long CANCEL_RETRY_DELAY_MILLIS = 2_000;
	private static final String ERROR_OUTSTANDING_REQUEST = "\"IDEMPOTENCY_OUTSTANDING_REQUEST\"";
	private static final String ERROR_PG_PROVIDER = "\"type\":\"PG_PROVIDER\"";

	private final RestClient portOneRestClient;
	private final PortOneProperties portOneProperties;

	@Override
	public PaymentGatewayInfo findPayment(String portonePaymentId) {
		PortOnePaymentResponse response;
		try {
			response = portOneRestClient.get()
				.uri(uriBuilder -> uriBuilder
					.path("/payments/{paymentId}")
					.queryParam("storeId", portOneProperties.getStoreId())
					.build(portonePaymentId))
				.retrieve()
				.body(PortOnePaymentResponse.class);
		} catch (HttpClientErrorException.NotFound e) {
			throw new BusinessException(PaymentErrorCode.PAYMENT_NOT_FOUND);
		} catch (RestClientException e) {
			log.warn("PortOne 결제 조회 실패: portonePaymentId={}", portonePaymentId, e);
			throw new BusinessException(PaymentErrorCode.PAYMENT_GATEWAY_ERROR);
		}
		if (response == null) {
			log.warn("PortOne 결제 조회 응답이 비어 있음: portonePaymentId={}", portonePaymentId);
			throw new BusinessException(PaymentErrorCode.PAYMENT_GATEWAY_ERROR);
		}
		return PaymentGatewayInfo.of(
			response.getId(),
			response.getStatus(),
			response.getTotalAmount(),
			response.getCancelledAmount(),
			response.getCurrency(),
			toMethod(response.getMethod()),
			toServerTime(response.getPaidAt()),
			toCancellations(response.getCancellations()));
	}

	@Override
	public PaymentGatewayCancelInfo cancelPayment(String portonePaymentId, long amount, long currentCancellableAmount,
		String reason, String idempotencyKey) {

		for (int attempt = 1; attempt <= MAX_CANCEL_ATTEMPTS; attempt++) {
			try {
				PortOneCancelResponse response = portOneRestClient.post()
					.uri("/payments/{paymentId}/cancel", portonePaymentId)
					.header("Idempotency-Key", "\"" + idempotencyKey + "\"")
					.body(PortOneCancelRequest.of(portOneProperties.getStoreId(), amount, currentCancellableAmount,
						reason))
					.retrieve()
					.body(PortOneCancelResponse.class);

				if (response == null || response.getCancellation() == null) {
					log.warn("PortOne 결제 취소 응답이 비어 있음: portonePaymentId={}", portonePaymentId);
					return PaymentGatewayCancelInfo.of(null, CANCEL_STATUS_REQUESTED);
				}
				PortOneCancelResponse.Cancellation cancellation = response.getCancellation();
				return PaymentGatewayCancelInfo.of(cancellation.getId(), cancellation.getStatus());
			} catch (HttpServerErrorException e) {
				// PG사가 거절한 경우(PG_PROVIDER)는 결과가 확정된 실패라 다시 시도하지 않는다 (예: 간편결제 부분취소 제한)
				if (e.getResponseBodyAsString().contains(ERROR_PG_PROVIDER)) {
					log.warn("PortOne 결제 취소 거절 (PG사): portonePaymentId={}, amount={}, response={}",
						portonePaymentId, amount, e.getResponseBodyAsString());
					return PaymentGatewayCancelInfo.of(null, CANCEL_STATUS_FAILED);
				}
				// 그 밖의 서버 오류는 결과를 알 수 없으므로 같은 멱등성 키로 다시 시도한다
				log.warn("PortOne 결제 취소 통신 실패 (시도 {}/{}): portonePaymentId={}", attempt, MAX_CANCEL_ATTEMPTS,
					portonePaymentId, e);
			} catch (ResourceAccessException e) {
				// 응답을 받지 못함 → 결과를 알 수 없으므로 같은 멱등성 키로 다시 시도한다
				log.warn("PortOne 결제 취소 통신 실패 (시도 {}/{}): portonePaymentId={}", attempt, MAX_CANCEL_ATTEMPTS,
					portonePaymentId, e);
			} catch (HttpClientErrorException.Conflict e) {
				if (!e.getResponseBodyAsString().contains(ERROR_OUTSTANDING_REQUEST)) {
					log.warn("PortOne 결제 취소 거절: portonePaymentId={}, amount={}", portonePaymentId, amount, e);
					return PaymentGatewayCancelInfo.of(null, CANCEL_STATUS_FAILED);
				}
				// 앞선 취소 요청이 아직 처리 중 -> 잠시 후 같은 멱등성 키로 결과를 다시 확인
				log.warn("PortOne 결제 취소 처리 중 (시도 {}/{}): portonePaymentId={}", attempt, MAX_CANCEL_ATTEMPTS,
					portonePaymentId);
				if (attempt < MAX_CANCEL_ATTEMPTS && !waitBeforeRetry()) {
					break;
				}
			} catch (RestClientException e) {
				log.warn("PortOne 결제 취소 거절: portonePaymentId={}, amount={}", portonePaymentId, amount, e);
				return PaymentGatewayCancelInfo.of(null, CANCEL_STATUS_FAILED);
			}
		}
		// 재시도 모두 실패 -> 관리자가 확인
		return PaymentGatewayCancelInfo.of(null, CANCEL_STATUS_REQUESTED);
	}

	// ================================ Helper =================================
	private boolean waitBeforeRetry() {
		try {
			Thread.sleep(CANCEL_RETRY_DELAY_MILLIS);
			return true;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return false;
		}
	}

	// "PaymentMethodCard" -> "CARD"
	private String toMethod(PortOnePaymentResponse.Method method) {
		if (method == null || method.getType() == null) {
			return null;
		}
		return method.getType().replace(METHOD_PREFIX, "").toUpperCase();
	}

	// PortOne 시각(UTC) -> 다른 시각 컬럼과 같은 서버 시간대
	private LocalDateTime toServerTime(String paidAt) {
		if (paidAt == null) {
			return null;
		}
		return OffsetDateTime.parse(paidAt).atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
	}

	// PortOne 취소 내역 -> 결제 게이트웨이 취소 건
	private List<PaymentGatewayInfo.Cancellation> toCancellations(
		List<PortOnePaymentResponse.Cancellation> cancellations) {
		return cancellations.stream()
			.map(cancellation -> PaymentGatewayInfo.Cancellation.of(
				cancellation.getId(), cancellation.getStatus(), cancellation.getTotalAmount()))
			.toList();
	}
}
