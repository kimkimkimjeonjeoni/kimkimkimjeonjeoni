package com.kimkimkimjeonjeoni.domain.conversation.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.kimkimkimjeonjeoni.domain.conversation.entity.ConversationMessage;

public interface ConversationMessageRepository extends JpaRepository<ConversationMessage, Long> {
	boolean existsByConversationIdAndClientMessageId(Long conversationId, String clientMessageId);

	/**
	 * 최신 메시지 목록 조회 (최신순, 커서 기반)
	 *
	 * <p> 선택 조건이 before 하나라 우선 QueryDSL이 아닌 @Query 사용
	 * @param before 첫 조회 시 null. 이후엔 이전에 조회한 목록 중 마지막(가장 오래된) 메시지 ID
	 */
	@Query("""
			SELECT m FROM ConversationMessage m
			WHERE m.conversation.id = :conversationId
				AND (:before IS NULL OR m.id < :before)
			ORDER BY m.id DESC
		""")
	Slice<ConversationMessage> findMessageList(Long conversationId, Long before, Pageable pageable);
}
