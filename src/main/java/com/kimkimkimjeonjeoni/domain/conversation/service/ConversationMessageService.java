package com.kimkimkimjeonjeoni.domain.conversation.service;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ConversationErrorCode;
import com.kimkimkimjeonjeoni.common.response.SliceResponse;
import com.kimkimkimjeonjeoni.domain.conversation.dto.message.ConversationMessageResponse;
import com.kimkimkimjeonjeoni.domain.conversation.dto.message.ConversationMessageSendRequest;
import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;
import com.kimkimkimjeonjeoni.domain.conversation.entity.ConversationMessage;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SenderType;
import com.kimkimkimjeonjeoni.domain.conversation.event.ConversationMessageCreatedEvent;
import com.kimkimkimjeonjeoni.domain.conversation.repository.ConversationMessageRepository;
import com.kimkimkimjeonjeoni.domain.conversation.repository.ConversationRepository;

import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ConversationMessageService {

	private final ConversationMessageRepository messageRepository;
	private final ConversationRepository conversationRepository;
	private final ApplicationEventPublisher eventPublisher;

	/**
	 * 메시지 생성
	 *
	 * <p> 멱등성 키 기반 메시지 중복 저장 방지
	 * <br> 성공 ACK 유실 등으로 재전송 시에 안전장치로 사용
	 * <br> 동시성으로 통과될 경우 저장 시에 UK 위반으로 예외 -> 이후 클라에서 재전송 시 중복이 이미 저장되었기에 성공 처리
	 */
	@Transactional
	public void createMessage(Long conversationId, Long userId, SenderType senderType,
		ConversationMessageSendRequest request) {

		// 멱등성 키 기반 메시지 중복 저장 방지
		if (messageRepository.existsByConversationIdAndClientMessageId(conversationId,
			request.getClientRequestId())) {
			return;
		}

		// 비관적 락 조회. 참여자 확인은 STOMP 문의 인가 인터셉터에서
		Conversation conversation = conversationRepository.findByIdForUpdate(conversationId)
			.orElseThrow(() -> new BusinessException(ConversationErrorCode.CONVERSATION_NOT_FOUND));

		if (!conversation.canSendMessage()) {
			throw new BusinessException(ConversationErrorCode.CONVERSATION_NOT_SENDABLE);
		}

		appendMessage(conversation, ConversationMessage.createUserMessage(
			conversation, request.getClientRequestId(), senderType, userId, request.getContent()));

		conversation.updateUserLastReadMessageId(senderType); // 사용자 읽음 포인터 최신화
	}

	/** 문의 메시지 목록 조회 */
	@Transactional
	public SliceResponse<ConversationMessageResponse> findConversationMessageList(
		Long conversationId, Long userId, SenderType sender, Long before, int size) {

		// 비관적 락 조회
		Conversation conversation = findConversationForUpdateOrThrow(conversationId, userId, sender);

		// TODO: 읽음 처리 API 구현 후 해당 로직 제거 (클라에서 조회, 읽음 처리 API를 별개로 호출)
		if (before == null) { // 채팅방 메시지 첫 조회시에만 읽음 처리
			conversation.updateUserLastReadMessageId(sender);
			// TODO: 토픽 발행.
		}

		Slice<ConversationMessage> slice = messageRepository.findMessageList(
			conversation.getId(), before, PageRequest.of(0, size));

		return SliceResponse.from(slice.map(ConversationMessageResponse::from));
	}

	// ----- 헬퍼 -----

	// 메시지 저장 -> 마지막 메시지 변경 -> 메시지 이벤트 발행
	void appendMessage(Conversation conversation, ConversationMessage message) {
		ConversationMessage savedMessage = messageRepository.save(message);
		conversation.updateLastMessage(savedMessage.getId(), savedMessage.getContent(), savedMessage.getCreatedAt());

		// 커밋 성공 시 리스너가 토픽으로 전달
		eventPublisher.publishEvent(new ConversationMessageCreatedEvent(
			conversation.getId(), ConversationMessageResponse.from(savedMessage)));
	}

	/** 참여자 검증 후 반환. 수정용 비관적 락 조회 {@link ConversationRepository#findByIdForUpdate(Long)} */
	private Conversation findConversationForUpdateOrThrow(Long conversationId, Long userId, SenderType sender) {
		Conversation conversation = conversationRepository.findByIdForUpdate(conversationId)
			.orElseThrow(() -> new BusinessException(ConversationErrorCode.CONVERSATION_NOT_FOUND));

		if (!conversation.isParticipant(userId, sender)) {
			throw new BusinessException(ConversationErrorCode.CONVERSATION_ACCESS_DENIED);
		}
		return conversation;
	}
}
