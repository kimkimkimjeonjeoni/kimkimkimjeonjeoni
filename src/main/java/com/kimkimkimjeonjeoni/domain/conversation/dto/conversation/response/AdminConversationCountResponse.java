package com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.response;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AdminConversationCountResponse {
	private final Long waitingCount; // 관리자 전체 대기 상담 수
	private final Long inProgressCount; // 담당 중인 상담 수
	private final Long unreadCount; // 담당 중 안 읽은 상담 수

	public static AdminConversationCountResponse of(Long waitingCount, Long inProgressCount, Long unreadCount) {
		return new AdminConversationCountResponse(waitingCount, inProgressCount, unreadCount);
	}
}
