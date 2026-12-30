package com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;
import com.kimkimkimjeonjeoni.domain.conversation.enums.ConversationStatus;
import com.kimkimkimjeonjeoni.domain.conversation.enums.InquiryType;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 관리자, 회원 공용 문의(채팅방) 상세 조회 응답
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ConversationDetailResponse {

	private final Long id;
	private final Long customerId; // 관리자의 경우 필요
	private final Long orderId;
	private final InquiryType inquiryType;
	private final ConversationStatus status;
	private final Long customerLastReadMessageId; // 읽음 표시용 (고객)
	private final Long adminLastReadMessageId; // 읽음 표시용 (관리자)
	private final LocalDateTime createdAt;
	private final LocalDateTime closedAt;
	private final LocalDateTime customerLeftAt; // 관리자의 경우 필요

	public static ConversationDetailResponse from(Conversation conversation) {
		return new ConversationDetailResponse(
			conversation.getId(),
			conversation.getCustomerId(),
			conversation.getOrderId(),
			conversation.getInquiryType(),
			conversation.getStatus(),
			conversation.getCustomerLastReadMessageId(),
			conversation.getAdminLastReadMessageId(),
			conversation.getCreatedAt(),
			conversation.getClosedAt(),
			conversation.getCustomerLeftAt());
	}
}
