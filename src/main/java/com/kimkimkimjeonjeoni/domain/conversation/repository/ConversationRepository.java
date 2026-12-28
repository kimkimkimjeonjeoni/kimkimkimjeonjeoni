package com.kimkimkimjeonjeoni.domain.conversation.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;

import jakarta.persistence.LockModeType;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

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
}
