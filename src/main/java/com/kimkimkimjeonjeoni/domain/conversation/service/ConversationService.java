package com.kimkimkimjeonjeoni.domain.conversation.service;

import java.util.Optional;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.event.AdminAccessRevokedEvent;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.response.SliceResponse;
import com.kimkimkimjeonjeoni.domain.conversation.dto.CursorRequest;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.request.AdminConversationSearchCond;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.request.ConversationCreateRequest;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.request.ConversationReadRequest;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.response.AdminConversationCountResponse;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.response.ConversationDetailResponse;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.response.ConversationReadResponse;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.response.ConversationSummaryResponse;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.response.CustomerConversationCountResponse;
import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;
import com.kimkimkimjeonjeoni.domain.conversation.entity.ConversationMessage;
import com.kimkimkimjeonjeoni.domain.conversation.enums.ConversationStatus;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SenderType;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SystemMessage;
import com.kimkimkimjeonjeoni.domain.conversation.event.ConversationReadEvent;
import com.kimkimkimjeonjeoni.domain.conversation.repository.ConversationRepository;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConversationService {

	private final ConversationRepository conversationRepository;
	private final OrderRepository orderRepository;
	private final ConversationFinder conversationFinder;
	private final ConversationMessageAppender messageAppender;
	private final ApplicationEventPublisher eventPublisher;

	/**
	 * 문의(채팅방) 생성
	 *
	 * <p> 메시지가 없는 빈 방 문제를 제거하기 위해 (채팅방 + 첫 메시지) 같은 트랜잭션에서 생성
	 * <p> 구독자가 없어 메시지 발행은 불필요하지만 마지막 메시지 업데이트 등 통일성을 위해,
	 * <br>{@link ConversationMessageAppender#appendUserMessage(Conversation, ConversationMessage)} 사용
	 */
	@Transactional
	public ConversationDetailResponse createConversation(Long customerId, ConversationCreateRequest request) {

		if (request.getOrderId() != null
			&& !orderRepository.existsByIdAndCustomerId(request.getOrderId(), customerId)) {
			throw new BusinessException(OrderErrorCode.ORDER_NOT_FOUND);
		}

		Conversation conversation = conversationRepository.save(
			Conversation.create(customerId, request.getOrderId(), request.getInquiryType()));

		messageAppender.appendSystemMessage(conversation, SystemMessage.CONVERSATION_STARTED);
		messageAppender.appendUserMessage(conversation,
			ConversationMessage.createFirstMessage(conversation, customerId, request.getContent()));
		return ConversationDetailResponse.from(conversation);
	}

	/** 문의 상세 조회 */
	public ConversationDetailResponse findConversation(Long conversationId, Long userId, SenderType sender) {
		Conversation conversation = conversationFinder.findParticipating(conversationId, userId, sender);
		return ConversationDetailResponse.from(conversation);
	}

	/** 고객 문의 목록 조회 (커서 기반) */
	public SliceResponse<ConversationSummaryResponse> findCustomerConversationList(Long customerId,
		CursorRequest request) {
		Slice<Conversation> slice = conversationRepository.findCustomerConversationList(
			customerId, request.getBefore(), PageRequest.of(0, request.getSize()));
		return SliceResponse.from(slice.map(ConversationSummaryResponse::forCustomer));
	}

	/** 관리자 문의 목록 조회 (페이징) */
	public PageResponse<ConversationSummaryResponse> findAdminConversationList(Long adminId,
		AdminConversationSearchCond cond) {
		Page<Conversation> page = conversationRepository.findAdminConversationList(adminId, cond);
		return PageResponse.from(page.map(ConversationSummaryResponse::forAdmin));
	}

	/** 고객 안 읽은 문의 수 조회 */
	public CustomerConversationCountResponse countCustomerUnread(Long customerId) {
		return CustomerConversationCountResponse.from(
			conversationRepository.countCustomerUnread(customerId));
	}

	/** 관리자 상담 수 조회 (대기, 내 담당, 내 담당 중 안 읽음) */
	public AdminConversationCountResponse countAdminConversations(Long adminId) {
		return AdminConversationCountResponse.of(
			conversationRepository.countByStatus(ConversationStatus.WAITING),
			conversationRepository.countByAdminIdAndStatus(adminId, ConversationStatus.IN_PROGRESS),
			conversationRepository.countAdminUnread(adminId, ConversationStatus.IN_PROGRESS));
	}

	/** 관리자 할당. 동시 배정은 비관적 락 조회로 방지 */
	@Transactional
	public ConversationDetailResponse assignAdmin(Long conversationId, Long adminId) {
		Conversation conversation = conversationFinder.findForUpdate(conversationId);
		conversation.assignAdmin(adminId);
		messageAppender.appendSystemMessage(conversation, SystemMessage.ADMIN_ASSIGNED);
		return ConversationDetailResponse.from(conversation);
	}

	/** 관리자 담당 해제 (세션 종료라 다른 구독들도 모두 취소되는 단점 존재) */
	@Transactional
	public void releaseAdmin(Long conversationId, Long adminId) {
		Conversation conversation = conversationFinder.findParticipatingForUpdate(conversationId, adminId,
			SenderType.ADMIN);
		conversation.releaseAdmin();
		eventPublisher.publishEvent(AdminAccessRevokedEvent.from(adminId));
		messageAppender.appendSystemMessage(conversation, SystemMessage.ADMIN_RELEASED);
	}

	/** 상담 종료 */
	@Transactional
	public void closeConversation(Long conversationId, Long adminId) {
		Conversation conversation = conversationFinder.findParticipatingForUpdate(conversationId, adminId,
			SenderType.ADMIN);
		conversation.close();
		messageAppender.appendSystemMessage(conversation, SystemMessage.CONVERSATION_CLOSED);
	}

	/** 읽음 처리. 읽은 위치가 바뀐 경우에만 이벤트 발행 */
	@Transactional
	public void readConversation(Long conversationId, Long userId, SenderType sender, ConversationReadRequest request) {
		Conversation conversation = conversationFinder.findParticipatingForUpdate(conversationId, userId, sender);
		Optional<Long> lastReadMessageId = conversation.read(sender, request.getLastReadMessageId());

		if (lastReadMessageId.isEmpty()) {
			return;
		}
		ConversationReadResponse response = ConversationReadResponse.of(sender, lastReadMessageId.get());
		eventPublisher.publishEvent(ConversationReadEvent.of(conversationId, response));
	}

	/** 문의 퇴장 (고객) */
	@Transactional
	public void leaveConversation(Long conversationId, Long customerId) {
		Conversation conversation = conversationFinder.findParticipatingForUpdate(conversationId, customerId,
			SenderType.CUSTOMER);
		messageAppender.appendSystemMessage(conversation, SystemMessage.CUSTOMER_LEFT);
		conversation.leave();
	}
}
