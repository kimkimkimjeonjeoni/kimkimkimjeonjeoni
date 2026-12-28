package com.kimkimkimjeonjeoni.domain.conversation.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.ConversationCreateRequest;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.ConversationDetailResponse;
import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;
import com.kimkimkimjeonjeoni.domain.conversation.entity.ConversationMessage;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SenderType;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SystemMessage;
import com.kimkimkimjeonjeoni.domain.conversation.repository.ConversationRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConversationService {

	private final ConversationRepository conversationRepository;
	private final ConversationMessageService conversationMessageService;

	/**
	 * 문의(채팅방) 생성
	 *
	 * <p> 메시지가 없는 빈 방 문제를 제거하기 위해 (채팅방 + 첫 메시지) 같은 트랜잭션에서 생성
	 * <p> 구독자가 없어 메시지 발행은 불필요하지만 마지막 메시지 업데이트 등 통일성을 위해,
	 * <br>{@link ConversationMessageService#appendMessage(Conversation, ConversationMessage)} 사용
	 */
	@Transactional
	public ConversationDetailResponse createConversation(Long customerId, ConversationCreateRequest request) {
		Conversation conversation = conversationRepository.save(
			Conversation.create(customerId, request.getOrderId(), request.getInquiryType()));

		appendSystemMessage(conversation, SystemMessage.CONVERSATION_STARTED);

		// 첫 메시지 생성 -> 채팅방 마지막 메시지 업데이트 -> 커밋 성공 시 토픽 전송 예약
		conversationMessageService.appendMessage(conversation,
			ConversationMessage.createFirstMessage(conversation, customerId, request.getContent()));

		conversation.updateUserLastReadMessageId(SenderType.CUSTOMER); // 사용자 읽기 포인터 최신화
		return ConversationDetailResponse.from(conversation);
	}

	// ----- 헬퍼 -----

	// 시스템 메시지 생성 -> 채팅방 마지막 메시지 업데이트 -> 커밋 성공 시 토픽 전송 예약
	private void appendSystemMessage(Conversation conversation, SystemMessage message) {
		conversationMessageService.appendMessage(conversation,
			ConversationMessage.createSystemMessage(conversation, message));
	}
}
