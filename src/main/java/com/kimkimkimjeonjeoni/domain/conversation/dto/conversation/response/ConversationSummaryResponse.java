package com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;
import com.kimkimkimjeonjeoni.domain.conversation.enums.ConversationStatus;
import com.kimkimkimjeonjeoni.domain.conversation.enums.InquiryType;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SenderType;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 관리자, 회원 공용 문의(채팅방) 목록 조회 응답
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ConversationSummaryResponse {

	private final Long id;
	private final InquiryType inquiryType;
	private final ConversationStatus status;
	private final boolean hasUnread;
	private final LastMessage lastMessage;
	private final LocalDateTime createdAt; // 관리자가 대기중인 문의 생성 시각 확인

	public static ConversationSummaryResponse forCustomer(Conversation conversation) {
		return of(conversation, conversation.hasUnread(SenderType.CUSTOMER));
	}

	public static ConversationSummaryResponse forAdmin(Conversation conversation) {
		return of(conversation, conversation.hasUnread(SenderType.ADMIN));
	}

	private static ConversationSummaryResponse of(Conversation conversation, boolean hasUnread) {
		return new ConversationSummaryResponse(
			conversation.getId(),
			conversation.getInquiryType(),
			conversation.getStatus(),
			hasUnread,
			LastMessage.from(conversation),
			conversation.getCreatedAt());
	}

	@Getter
	@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
	public static class LastMessage {
		private final Long id; // 고객이 목록 조회 시 커서
		private final String content;
		private final LocalDateTime createdAt;

		private static LastMessage from(Conversation conversation) {
			return new LastMessage(
				conversation.getLastMessageId(),
				conversation.getLastMessageContent(),
				conversation.getLastMessageCreatedAt());
		}
	}
}
