package com.kimkimkimjeonjeoni.domain.conversation.entity;

import java.time.LocalDateTime;
import java.util.Optional;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ConversationErrorCode;
import com.kimkimkimjeonjeoni.domain.conversation.enums.ConversationStatus;
import com.kimkimkimjeonjeoni.domain.conversation.enums.InquiryType;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SenderType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "conversations", indexes = {
	@Index(name = "idx_conversations_status", // 관리자 대기 상담 오래된 순 목록
		columnList = "status"),
	@Index(name = "idx_conversations_admin_status_last_msg", // 관리자 본인 담당 상담중, 종료 최근 메시지 순 목록
		columnList = "admin_id, status, last_message_id"),
	@Index(name = "idx_conversations_customer_last_msg", // 고객별 문의 최근 메시지 순 목록
		columnList = "customer_id, last_message_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Conversation {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long adminId; // 배정 전이거나 담당 취소 시 null

	@Column(nullable = false, updatable = false)
	private Long customerId;

	private Long orderId; // 주문 관련 문의 아닐 경우 null

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 20)
	private InquiryType inquiryType;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 20)
	private ConversationStatus status;

	private Long lastMessageId; // 목록 조회를 위한 반정규화

	@Column(length = 1000)
	private String lastMessageContent; // 목록 조회를 위한 반정규화

	private LocalDateTime lastMessageCreatedAt; // 목록 조회를 위한 반정규화

	private Long customerLastReadMessageId;

	private Long adminLastReadMessageId;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt;

	private LocalDateTime closedAt;

	private LocalDateTime customerLeftAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Conversation(Long customerId, Long orderId, InquiryType inquiryType) {
		this.customerId = customerId;
		this.orderId = orderId;
		this.inquiryType = inquiryType;
		this.status = ConversationStatus.WAITING;
	}

	public static Conversation create(Long customerId, Long orderId, InquiryType inquiryType) {
		return Conversation.builder()
			.customerId(customerId)
			.orderId(orderId)
			.inquiryType(inquiryType)
			.build();
	}

	public void validateParticipant(Long userId, SenderType sender) {
		boolean isParticipant = switch (sender) {
			case ADMIN -> isAssignedTo(userId);
			case CUSTOMER -> isOwnedBy(userId) && this.customerLeftAt == null;
			case SYSTEM -> throw invalidSender(sender);
		};

		if (!isParticipant) {
			throw new BusinessException(ConversationErrorCode.CONVERSATION_ACCESS_DENIED);
		}
	}

	private boolean isAssignedTo(Long adminId) {
		return (this.adminId != null) && (this.adminId.equals(adminId));
	}

	private boolean isOwnedBy(Long customerId) {
		return this.customerId.equals(customerId);
	}

	public void validateSendMessage() {
		if ((this.status == ConversationStatus.CLOSED) || (this.customerLeftAt != null)) {
			throw new BusinessException(ConversationErrorCode.CONVERSATION_NOT_SENDABLE);
		}
	}

	// 목록 조회를 위한 반정규화
	public void updateLastMessage(Long messageId, String content, LocalDateTime createdAt) {
		this.lastMessageId = messageId;
		this.lastMessageContent = content;
		this.lastMessageCreatedAt = createdAt;
	}

	// 읽음 포인터가 앞으로 바뀐 경우에만 해당 포인터 반환
	public Optional<Long> read(SenderType reader, Long messageId) {
		Long readUntil = Math.min(messageId, this.lastMessageId); // 마지막 메시지를 넘어가지 않음
		Long current = lastReadMessageIdOf(reader);

		if (current != null && readUntil <= current) {
			return Optional.empty();
		}
		updateLastReadMessageId(reader, readUntil);
		return Optional.of(readUntil);
	}

	private Long lastReadMessageIdOf(SenderType reader) {
		return switch (reader) {
			case ADMIN -> adminLastReadMessageId;
			case CUSTOMER -> customerLastReadMessageId;
			case SYSTEM -> throw invalidSender(reader);
		};
	}

	private void updateLastReadMessageId(SenderType reader, Long messageId) {
		switch (reader) {
			case ADMIN -> adminLastReadMessageId = messageId;
			case CUSTOMER -> customerLastReadMessageId = messageId;
			case SYSTEM -> throw invalidSender(reader);
		}
	}

	public boolean hasUnread(SenderType reader) {
		return isUnread(lastReadMessageIdOf(reader));
	}

	private boolean isUnread(Long lastReadMessageId) {
		return (lastReadMessageId == null) || (lastReadMessageId < this.lastMessageId);
	}

	public void assignAdmin(Long adminId) {
		transitTo(ConversationStatus.IN_PROGRESS);
		this.adminId = adminId;
	}

	public void releaseAdmin() {
		transitTo(ConversationStatus.WAITING);
		this.adminId = null;
		this.adminLastReadMessageId = null;
	}

	public void close() {
		transitTo(ConversationStatus.CLOSED);
		this.closedAt = LocalDateTime.now();
	}

	public void leave() {
		LocalDateTime now = LocalDateTime.now();
		if (this.status != ConversationStatus.CLOSED) {
			transitTo(ConversationStatus.CLOSED);
			this.closedAt = now;
		}
		this.customerLeftAt = now;
	}

	private void transitTo(ConversationStatus next) {
		if (!this.status.canTransitTo(next)) {
			throw new BusinessException(ConversationErrorCode.CONVERSATION_STATUS_NOT_CHANGEABLE);
		}
		this.status = next;
	}

	// 고객/관리자만 가능한 기능에 다른 SenderType이 들어온 경우 (서버 호출 오류)
	private static IllegalArgumentException invalidSender(SenderType sender) {
		return new IllegalArgumentException("사용자가 아닙니다. senderType=" + sender);
	}
}
