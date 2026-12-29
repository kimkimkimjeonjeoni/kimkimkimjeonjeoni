package com.kimkimkimjeonjeoni.domain.conversation.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ConversationErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.response.SliceResponse;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.AdminConversationSearchCond;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.ConversationCreateRequest;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.ConversationDetailResponse;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.ConversationSummaryResponse;
import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;
import com.kimkimkimjeonjeoni.domain.conversation.entity.ConversationMessage;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SenderType;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SystemMessage;
import com.kimkimkimjeonjeoni.domain.conversation.repository.ConversationRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConversationService {

	private final ConversationRepository conversationRepository;
	private final ConversationMessageService conversationMessageService;

	/**
	 * 문의(채팅방) 생성
	 *
	 * <p> 메시지가 없는 빈 방 문제를 제거하기 위해 (채팅방 + 첫 메시지) 같은 트랜잭션에서 생성
	 * <p> 구독자가 없어 메시지 발행은 불필요하지만 마지막 메시지 업데이트 등 통일성을 위해,
	 * <br>{@link ConversationMessageService#appendMessage(Conversation, ConversationMessage)} 사용
	 */
	@Transactional
	public ConversationDetailResponse createConversation(Long customerId, ConversationCreateRequest request) {
		Conversation conversation = conversationRepository.save(
			Conversation.create(customerId, request.getOrderId(), request.getInquiryType()));

		appendSystemMessage(conversation, SystemMessage.CONVERSATION_STARTED);

		// 첫 메시지 생성 -> 채팅방 마지막 메시지 업데이트 -> 커밋 성공 시 토픽 전송 예약
		conversationMessageService.appendMessage(conversation,
			ConversationMessage.createFirstMessage(conversation, customerId, request.getContent()));

		conversation.updateUserLastReadMessageId(SenderType.CUSTOMER); // 사용자 읽기 포인터 최신화
		return ConversationDetailResponse.from(conversation);
	}

	/** 문의 상세 조회 */
	public ConversationDetailResponse findConversation(Long userId, Long conversationId, SenderType sender) {
		Conversation conversation = conversationRepository.findById(conversationId)
			.orElseThrow(() -> new BusinessException(ConversationErrorCode.CONVERSATION_NOT_FOUND));

		validateParticipant(conversation, userId, sender);
		return ConversationDetailResponse.from(conversation);
	}

	/** 고객 문의 목록 조회 (커서 기반) */
	public SliceResponse<ConversationSummaryResponse> findCustomerConversationList(Long customerId, Long before,
		int size) {
		Slice<Conversation> slice = conversationRepository.findCustomerConversationList(
			customerId, before, PageRequest.of(0, size));

		return SliceResponse.from(slice.map((conversation) -> ConversationSummaryResponse.of(conversation,
			conversation.hasUnread(SenderType.CUSTOMER))));
	}

	/** 관리자 문의 목록 조회 (페이징) */
	public PageResponse<ConversationSummaryResponse> findAdminConversationList(Long adminId,
		AdminConversationSearchCond cond) {
		Page<Conversation> page = conversationRepository.findAdminConversationList(adminId, cond);

		return PageResponse.from(page.map(
			(conversation) -> ConversationSummaryResponse.of(conversation, conversation.hasUnread(SenderType.ADMIN))));
	}

	/**
	 * 관리자 할당
	 *
	 * <p> 동시 배정은 비관적 락 조회로 방지
	 */
	@Transactional
	public ConversationDetailResponse assignAdmin(Long adminId, Long conversationId) {
		Conversation conversation = findConversationOrThrow(conversationId);
		conversation.assignAdmin(adminId);
		appendSystemMessage(conversation, SystemMessage.CONVERSATION_ASSIGNED);
		return ConversationDetailResponse.from(conversation);
	}

	/**
	 * 관리자 담당 해제
	 *
	 * <p> TODO: 담당 해제 후 구독 취소 방법
	 */
	@Transactional
	public void releaseAdmin(Long adminId, Long conversationId) {
		Conversation conversation = findParticipatingConversationOrThrow(conversationId, adminId, SenderType.ADMIN);
		conversation.releaseAdmin();
		appendSystemMessage(conversation, SystemMessage.CONVERSATION_RELEASED);
	}

	/** 상담 종료 */
	@Transactional
	public void close(Long adminId, Long conversationId) {
		Conversation conversation = findParticipatingConversationOrThrow(conversationId, adminId, SenderType.ADMIN);
		conversation.close();
		appendSystemMessage(conversation, SystemMessage.CONVERSATION_CLOSED);
	}

	// ----- 헬퍼 -----

	/** 수정용 비관적 락 조회 {@link ConversationRepository#findByIdForUpdate(Long)} */
	private Conversation findConversationOrThrow(Long conversationId) {
		return conversationRepository.findByIdForUpdate(conversationId)
			.orElseThrow(() -> new BusinessException(ConversationErrorCode.CONVERSATION_NOT_FOUND));
	}

	// 참여자 확인 검증
	private void validateParticipant(Conversation conversation, Long userId, SenderType sender) {
		if (!conversation.isParticipant(userId, sender)) {
			throw new BusinessException(ConversationErrorCode.CONVERSATION_ACCESS_DENIED);
		}
	}

	// 수정용 비관적 락 조회 + 참여자 확인 검증
	private Conversation findParticipatingConversationOrThrow(Long conversationId, Long userId, SenderType sender) {
		Conversation conversation = findConversationOrThrow(conversationId);
		validateParticipant(conversation, userId, sender);
		return conversation;
	}

	// 시스템 메시지 생성 -> 채팅방 마지막 메시지 업데이트 -> 커밋 성공 시 토픽 전송 예약
	private void appendSystemMessage(Conversation conversation, SystemMessage message) {
		conversationMessageService.appendMessage(conversation,
			ConversationMessage.createSystemMessage(conversation, message));
	}
}
