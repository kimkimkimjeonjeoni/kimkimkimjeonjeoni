package com.kimkimkimjeonjeoni.domain.conversation.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.kimkimkimjeonjeoni.domain.conversation.enums.SenderType;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SystemMessage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 복합 UK : 채팅방 내 메시지 멱등성 키. 중복 여부 확인에 인덱스로도 사용
// Idx : 문의(채팅)별 메시지 목록 ID순 조회 (메시지 최신순 커서 조회에 사용)
@Entity
@Table(name = "conversation_messages",
	uniqueConstraints = @UniqueConstraint(name = "uk_conversation_messages_client_message", columnNames = {
		"conversation_id", "client_message_id"}),
	indexes = {
		@Index(name = "idx_conversation_messages_conversation", columnList = "conversation_id")
	})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Immutable // 설계 상 메시지 모든 필드 수정 불가
public class ConversationMessage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// 컨벤션에 따라 JPA 연관 사용
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(nullable = false)
	private Conversation conversation;

	@Column(length = 36)
	private String clientMessageId; // 멱등성 키 (UUID), SYSTEM, 첫 메시지일 경우 null

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 20)
	private SenderType senderType;

	private Long senderId; // SYSTEM일 경우 null

	@Column(nullable = false, length = 1000)
	private String content;

	@CreationTimestamp
	@Column(nullable = false)
	private LocalDateTime createdAt;

	@Builder(access = AccessLevel.PRIVATE)
	private ConversationMessage(Conversation conversation, String clientMessageId,
		SenderType senderType, Long senderId, String content) {
		this.conversation = conversation;
		this.clientMessageId = clientMessageId;
		this.senderType = senderType;
		this.senderId = senderId;
		this.content = content;
	}

	public static ConversationMessage createFirstMessage(Conversation conversation, Long customerId, String content) {
		return ConversationMessage.builder()
			.conversation(conversation)
			.senderType(SenderType.CUSTOMER)
			.senderId(customerId)
			.content(content)
			.build();
	}

	public static ConversationMessage createUserMessage(Conversation conversation, String clientMessageId,
		SenderType senderType, Long senderId, String content) {
		return ConversationMessage.builder()
			.conversation(conversation)
			.clientMessageId(clientMessageId)
			.senderType(senderType)
			.senderId(senderId)
			.content(content)
			.build();
	}

	public static ConversationMessage createSystemMessage(Conversation conversation, SystemMessage message) {
		return ConversationMessage.builder()
			.conversation(conversation)
			.senderType(SenderType.SYSTEM)
			.content(message.getContent())
			.build();
	}
}
