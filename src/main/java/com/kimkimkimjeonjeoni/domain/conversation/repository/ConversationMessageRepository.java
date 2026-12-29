package com.kimkimkimjeonjeoni.domain.conversation.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.conversation.entity.ConversationMessage;

public interface ConversationMessageRepository extends JpaRepository<ConversationMessage, Long> {
	boolean existsByConversationIdAndClientMessageId(Long conversationId, String clientMessageId);
}
