package com.kimkimkimjeonjeoni.domain.conversation.service;

import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ConversationErrorCode;
import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SenderType;
import com.kimkimkimjeonjeoni.domain.conversation.repository.ConversationRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ConversationFinder {
	private final ConversationRepository conversationRepository;

	// 참여중인 문의 조회. 문의 상세 조회 등 변경이 없는 문의 조회에 사용
	public Conversation findParticipatingConversation(Long conversationId, Long userId, SenderType sender) {
		Conversation conversation = conversationRepository.findById(conversationId)
			.orElseThrow(() -> new BusinessException(ConversationErrorCode.CONVERSATION_NOT_FOUND));

		conversation.validateParticipant(userId, sender);
		return conversation;
	}

	// 문의 조회 (비관적 락). 관리자 할당 등 참여자 확인이 불필요하고 변경이 있는 문의 조회에 사용
	public Conversation findConversationForUpdate(Long conversationId) {
		return conversationRepository.findByIdForUpdate(conversationId)
			.orElseThrow(() -> new BusinessException(ConversationErrorCode.CONVERSATION_NOT_FOUND));
	}

	// 참여중인 문의 조회 (비관적 락). 대부분의 경우 사용. 참여자 확인 및 변경이 있는 문의 조회에 사용
	public Conversation findParticipatingConversationForUpdate(Long conversationId, Long userId, SenderType sender) {
		Conversation conversation = findConversationForUpdate(conversationId);
		conversation.validateParticipant(userId, sender);
		return conversation;
	}
}
