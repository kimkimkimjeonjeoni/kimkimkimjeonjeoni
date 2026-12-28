package com.kimkimkimjeonjeoni.domain.conversation.controller;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import com.kimkimkimjeonjeoni.common.websocket.payload.StompAck;
import com.kimkimkimjeonjeoni.common.websocket.payload.StompMessagePayload;
import com.kimkimkimjeonjeoni.common.websocket.security.WebSocketAuthUser;
import com.kimkimkimjeonjeoni.domain.conversation.dto.message.ConversationMessageSendRequest;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SenderType;
import com.kimkimkimjeonjeoni.domain.conversation.service.ConversationMessageService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * STOMP 문의 SEND 컨트롤러
 *
 * <p> 메시지 신뢰성을 재전송으로 보장
 * <br> 클라에서 재전송 여부를 판단하기 위해 DB 커밋 여부에 따라 성공/실패 ACK 반환 (개인 구독 경로)
 * <br> - 이후 토픽 메시지 유실되더라도 HTTP 재조회로 가능하므로 기준은 DB 커밋 여부
 *
 * <p> 성공 ACK일 경우, 클라에서 전송 완료 표시
 * <br> - 성공 ACK이 유실될 경우 클라는 타임아웃으로 재전송하되 멱등성 키로 확인 후 다시 성공 ACK 반환
 *
 * <p> 실패 ACK일 경우, 페이로드에 따라 재전송 여부 결정
 */
@Controller
@RequiredArgsConstructor
public class StompConversationMessageController {

	private final ConversationMessageService messageService;

	@SendToUser(destinations = "/queue/ack", broadcast = false)
	@MessageMapping("/conversations/{conversationId}/messages")
	public StompMessagePayload<StompAck> send(
		@DestinationVariable
		Long conversationId,
		@Valid
		@Payload
		ConversationMessageSendRequest request,
		WebSocketAuthUser authUser) {
		messageService.createMessage(
			conversationId, authUser.getId(), SenderType.from(authUser.getType()), request);

		// 메시지 저장 성공 또는 이미 존재할 경우 성공 ACK 반환
		return StompMessagePayload.ackSuccess(request.getClientRequestId());
	}
}
