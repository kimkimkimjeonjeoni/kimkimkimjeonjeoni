package com.kimkimkimjeonjeoni.infra.portone.webhook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentWebhookResult;
import com.kimkimkimjeonjeoni.domain.payment.facade.PaymentWebhookFacade;
import com.kimkimkimjeonjeoni.infra.portone.webhook.entity.WebhookEvent;
import com.kimkimkimjeonjeoni.infra.portone.webhook.entity.WebhookStatus;
import com.kimkimkimjeonjeoni.infra.portone.webhook.repository.WebhookEventRepository;
import com.kimkimkimjeonjeoni.infra.portone.webhook.service.WebhookEventService;

import jakarta.servlet.Filter;

@SpringBootTest(properties = {
	"portone.store-id=test-store",
	"portone.webhook-secret=whsec_" + PortOneWebhookTest.SECRET})
class PortOneWebhookTest {

	static final String SECRET = "dGVzdC13ZWJob29rLXNlY3JldA==";
	private static final String PAYMENT_ID = "payment-id";
	private static final String BODY = """
		{"type":"Transaction.Paid","timestamp":"2026-12-29T00:00:00.000Z",\
		"data":{"paymentId":"payment-id","storeId":"test-store","transactionId":"tx-id"}}""";

	@Autowired
	private WebApplicationContext context;
	@Autowired
	private Filter springSecurityFilterChain;
	@MockitoSpyBean
	private WebhookEventRepository webhookEventRepository;
	@Autowired
	private WebhookEventService webhookEventService;
	@MockitoBean
	private PaymentWebhookFacade paymentWebhookFacade;

	private final String webhookId = "test-" + UUID.randomUUID();
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(springSecurityFilterChain).build();
	}

	@AfterEach
	void tearDown() {
		webhookEventRepository.findByWebhookId(webhookId).ifPresent(webhookEventRepository::delete);
	}

	@Test
	@DisplayName("같은 웹훅이 두 번 와도 로그인 없이 200으로 응답하고 결제에는 한 번만 반영한다")
	void receiveWebhook_twice_appliesOnce() throws Exception {
		given(paymentWebhookFacade.handlePaid(PAYMENT_ID)).willReturn(PaymentWebhookResult.APPLIED);

		send(BODY).andExpect(status().isOk());
		send(BODY).andExpect(status().isOk());

		then(paymentWebhookFacade).should(times(1)).handlePaid(PAYMENT_ID);
		assertThat(webhookEventRepository.findByWebhookId(webhookId)).get()
			.extracting(WebhookEvent::getStatus).isEqualTo(WebhookStatus.PROCESSED);
	}

	@Test
	@DisplayName("동시에 온 같은 웹훅이 먼저 저장돼 중복 키로 충돌해도 200으로 응답하고 한 번만 반영한다")
	void receiveWebhook_duplicateKey_treatedAsDuplicate() throws Exception {
		given(paymentWebhookFacade.handlePaid(PAYMENT_ID)).willReturn(PaymentWebhookResult.APPLIED);
		send(BODY).andExpect(status().isOk());
		Optional<WebhookEvent> saved = webhookEventRepository.findByWebhookId(webhookId);
		// 처음 조회할 때는 아직 저장되기 전이었던 상황
		doReturn(Optional.empty()).doReturn(saved).when(webhookEventRepository).findByWebhookId(webhookId);

		send(BODY).andExpect(status().isOk());

		then(paymentWebhookFacade).should(times(1)).handlePaid(PAYMENT_ID);
	}

	@Test
	@DisplayName("서명이 본문과 맞지 않는 웹훅은 400으로 거절하고 기록하지 않는다")
	void receiveWebhook_invalidSignature_rejected() throws Exception {
		send("다른 본문").andExpect(status().isBadRequest());

		then(paymentWebhookFacade).should(never()).handlePaid(any());
		assertThat(webhookEventRepository.findByWebhookId(webhookId)).isEmpty();
	}

	@Test
	@DisplayName("처리 중 락 대기에 실패하면 FAILED로 기록하고 5xx로 응답한다")
	void receiveWebhook_lockFailure_returnsServerError() throws Exception {
		given(paymentWebhookFacade.handlePaid(PAYMENT_ID))
			.willThrow(new PessimisticLockingFailureException("락 대기 실패"));

		send(BODY).andExpect(status().is5xxServerError());

		assertThat(webhookEventRepository.findByWebhookId(webhookId)).get()
			.extracting(WebhookEvent::getStatus).isEqualTo(WebhookStatus.FAILED);
	}

	@Test
	@DisplayName("다른 요청이 먼저 수동 확인 대상으로 기록했으면 늦게 끝난 실패가 덮어쓰지 않는다")
	void receiveWebhook_lateFailure_keepsDoneStatus() throws Exception {
		given(paymentWebhookFacade.handlePaid(PAYMENT_ID)).willAnswer(invocation -> {
			Long eventId = webhookEventRepository.findByWebhookId(webhookId).orElseThrow().getId();
			webhookEventService.markCheckRequired(eventId, "수동 확인 사유");
			throw new PessimisticLockingFailureException("락 대기 실패");
		});

		send(BODY).andExpect(status().is5xxServerError());

		assertThat(webhookEventRepository.findByWebhookId(webhookId)).get()
			.extracting(WebhookEvent::getStatus, WebhookEvent::getReason)
			.containsExactly(WebhookStatus.CHECK_REQUIRED, "수동 확인 사유");
	}

	@Test
	@DisplayName("본문이 없는 웹훅은 400으로 거절한다")
	void receiveWebhook_withoutBody_rejected() throws Exception {
		mockMvc.perform(post("/webhooks/portone")).andExpect(status().isBadRequest());
	}

	// 본문은 항상 BODY를 보내고, 서명은 signedBody로 만든다
	private ResultActions send(String signedBody) throws Exception {
		String timestamp = String.valueOf(Instant.now().getEpochSecond());
		Mac mac = Mac.getInstance("HmacSHA256");
		mac.init(new SecretKeySpec(Base64.getDecoder().decode(SECRET), "HmacSHA256"));
		byte[] signature = mac.doFinal(
			(webhookId + "." + timestamp + "." + signedBody).getBytes(StandardCharsets.UTF_8));

		return mockMvc.perform(post("/webhooks/portone")
			.contentType(MediaType.APPLICATION_JSON)
			.content(BODY)
			.header("webhook-id", webhookId)
			.header("webhook-timestamp", timestamp)
			.header("webhook-signature", "v1," + Base64.getEncoder().encodeToString(signature)));
	}
}
