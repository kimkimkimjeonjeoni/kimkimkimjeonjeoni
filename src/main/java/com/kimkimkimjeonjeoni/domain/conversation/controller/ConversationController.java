package com.kimkimkimjeonjeoni.domain.conversation.controller;

import static com.kimkimkimjeonjeoni.domain.conversation.controller.ValidationMessage.*;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.SliceResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.ConversationCreateRequest;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.ConversationDetailResponse;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.ConversationSummaryResponse;
import com.kimkimkimjeonjeoni.domain.conversation.dto.message.ConversationMessageResponse;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SenderType;
import com.kimkimkimjeonjeoni.domain.conversation.service.ConversationMessageService;
import com.kimkimkimjeonjeoni.domain.conversation.service.ConversationService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/conversations")
@PreAuthorize("hasRole('CUSTOMER')")
public class ConversationController {
	private final ConversationService conversationService;
	private final ConversationMessageService messageService;

	@PostMapping
	public ResponseEntity<ConversationDetailResponse> createConversation(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		ConversationCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(
			conversationService.createConversation(authUser.getId(), request));
	}

	@GetMapping("/{conversationId}")
	public ResponseEntity<ConversationDetailResponse> findConversation(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Positive(message = CONVERSATION_ID_POSITIVE)
		@PathVariable
		Long conversationId) {
		return ResponseEntity.ok().body(
			conversationService.findConversation(authUser.getId(), conversationId, SenderType.CUSTOMER));
	}

	@GetMapping
	public ResponseEntity<SliceResponse<ConversationSummaryResponse>> findConversationList(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Positive(message = BEFORE_POSITIVE)
		@RequestParam(required = false)
		Long before,
		@Positive(message = SIZE_POSITIVE)
		@Max(value = 100, message = SIZE_MAX)
		@RequestParam(defaultValue = "20")
		int size) {
		return ResponseEntity.ok().body(
			conversationService.findCustomerConversationList(authUser.getId(), before, size));
	}

	@GetMapping("/{conversationId}/messages")
	public ResponseEntity<SliceResponse<ConversationMessageResponse>> findConversationMessageList(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Positive(message = CONVERSATION_ID_POSITIVE)
		@PathVariable
		Long conversationId,
		@Positive(message = BEFORE_POSITIVE)
		@RequestParam(required = false)
		Long before,
		@Positive(message = SIZE_POSITIVE)
		@Max(value = 100, message = SIZE_MAX)
		@RequestParam(defaultValue = "30")
		int size) {
		return ResponseEntity.ok().body(
			messageService.findConversationMessageList(conversationId, authUser.getId(), SenderType.CUSTOMER, before,
				size));
	}
}
