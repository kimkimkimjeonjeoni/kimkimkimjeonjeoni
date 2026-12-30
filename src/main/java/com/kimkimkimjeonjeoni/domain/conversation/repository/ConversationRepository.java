package com.kimkimkimjeonjeoni.domain.conversation.repository;

import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;
import com.kimkimkimjeonjeoni.domain.conversation.enums.ConversationStatus;

import jakarta.persistence.LockModeType;

public interface ConversationRepository extends JpaRepository<Conversation, Long>, ConversationRepositoryCustom {

	/**
	 * 채팅방 수정용 비관적 락 조회
	 *
	 * <p> 동시성 문제 : 채팅방 수정(메시지 생성, 배정, 해제, 종료 등)이 동시에 실행될 경우, 변경 감지로 전체 컬럼을 UPDATE해 나중 커밋이 앞의 변경 덮어씀
	 * <br> status, adminId : 종료, 해제 중 동시에 다른 작업 실행 시 취소될 수 있음. 동시 배정 시 나중에 커밋한 관리자로 바뀜
	 * <br> lastMessage : 메시지 생성 (전송, 시스템 메시지) 중 동시에 다른 작업 실행 시 이전 메시지로 돌아갈 수 있음
	 * <br> lastReadMessageId : 읽음 처리 중 동시에 다른 작업 실행 시 이전 값으로 돌아가 안 읽음으로 표시될 수 있음
	 *
	 * <p> 실패 없이 순서대로 처리되어, 낙관적 락처럼 관련 로직마다 재시도 로직 구현 불필요 (구현 복잡도 감소)
	 * <p> 1:1 문의라 동시 요청이 적어 락 대기 및 대기 중 커넥션 점유 영향이 작음
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT c FROM Conversation c WHERE c.id = :conversationId")
	Optional<Conversation> findByIdForUpdate(Long conversationId);

	/**
	 * 고객 문의 목록 조회 (최신 메시지순, 커서 기반, 나가지 않은 방)
	 *
	 * <p> 선택 조건이 before 하나라 우선 QueryDSL이 아닌 @Query 사용
	 * @param before 첫 조회 시 null. 이후엔 이전에 조회한 마지막 채팅방의 lastMessageId
	 */
	@Query("""
			SELECT c FROM Conversation c
			WHERE c.customerId = :customerId
				AND c.customerLeftAt IS NULL
				AND (:before IS NULL OR c.lastMessageId < :before)
			ORDER BY c.lastMessageId DESC
		""")
	Slice<Conversation> findCustomerConversationList(Long customerId, Long before, Pageable pageable);

	@Query("""
			SELECT COUNT(c) FROM Conversation c
			WHERE c.customerId = :customerId
				AND c.customerLeftAt IS NULL
				AND c.customerLastReadMessageId < c.lastMessageId
		""")
	Long countCustomerUnread(Long customerId);

	/** 관리자 전체 대기 상담 수 조회 */
	Long countByStatus(ConversationStatus status);

	/** 관리자 담당 중인 상담 수 조회 */
	Long countByAdminIdAndStatus(Long adminId, ConversationStatus status);

	/** 관리자가 담당 중 안 읽은 상담 수 조회  */
	@Query("""
		SELECT COUNT(c) FROM Conversation c
		WHERE c.adminId = :adminId AND c.status = :status
			AND (c.adminLastReadMessageId IS NULL OR c.adminLastReadMessageId < c.lastMessageId)
		""")
	Long countAdminUnread(Long adminId, ConversationStatus status);
}
