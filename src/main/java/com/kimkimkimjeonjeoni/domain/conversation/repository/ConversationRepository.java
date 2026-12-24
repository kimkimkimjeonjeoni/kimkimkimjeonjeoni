package com.kimkimkimjeonjeoni.domain.conversation.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {
}
