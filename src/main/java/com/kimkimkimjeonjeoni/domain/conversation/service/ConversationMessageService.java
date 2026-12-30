package com.kimkimkimjeonjeoni.domain.conversation.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.response.SliceResponse;
import com.kimkimkimjeonjeoni.domain.conversation.dto.CursorRequest;
import com.kimkimkimjeonjeoni.domain.conversation.dto.message.ConversationMessageRequest;
import com.kimkimkimjeonjeoni.domain.conversation.dto.message.ConversationMessageResponse;
import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;
import com.kimkimkimjeonjeoni.domain.conversation.entity.ConversationMessage;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SenderType;
import com.kimkimkimjeonjeoni.domain.conversation.repository.ConversationMessageRepository;

import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ConversationMessageService {

	private final ConversationMessageRepository messageRepository;
	private final ConversationFinder conversationFinder;
	private final ConversationMessageAppender messageAppender;

	/**
	 * 메시지 생성
	 *
	 * <p> 멱등성 키 기반 메시지 중복 저장 방지
	 * <br> 성공 ACK 유실 등으로 재전송 시에 안전장치로 사용
	 * <br> 동시성으로 통과될 경우 저장 시에 UK 위반으로 예외 -> 이후 클라에서 재전송 시 중복이 이미 저장되었기에 성공 처리
	 */
	@Transactional
	public void createMessage(Long conversationId, Long userId, SenderType sender, ConversationMessageRequest request) {
		// 멱등성 키 기반 메시지 중복 저장 방지
		if (messageRepository.existsByConversationIdAndClientMessageId(conversationId, request.getClientRequestId())) {
			return;
		}

		Conversation conversation = conversationFinder.findParticipatingForUpdate(conversationId, userId, sender);
		conversation.validateSendMessage();

		messageAppender.appendUserMessage(conversation, ConversationMessage.createUserMessage(
			conversation, request.getClientRequestId(), sender, userId, request.getContent()));
	}

	/** 문의 메시지 목록 조회 */
	public SliceResponse<ConversationMessageResponse> findConversationMessageList(
		Long conversationId, Long userId, SenderType sender, CursorRequest request) {

		Conversation conversation = conversationFinder.findParticipating(conversationId, userId, sender);

		Slice<ConversationMessage> slice = messageRepository.findMessageList(
			conversation.getId(), request.getBefore(), PageRequest.of(0, request.getSize()));

		return SliceResponse.from(slice.map(ConversationMessageResponse::from));
	}
}
