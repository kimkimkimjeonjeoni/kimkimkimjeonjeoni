package com.kimkimkimjeonjeoni.domain.conversation.repository;

import org.springframework.data.domain.Page;

import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.request.AdminConversationSearchCond;
import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;

public interface ConversationRepositoryCustom {
	Page<Conversation> findAdminConversationList(Long adminId, AdminConversationSearchCond cond);
}
