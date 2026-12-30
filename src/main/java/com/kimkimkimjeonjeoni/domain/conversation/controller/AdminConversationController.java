package com.kimkimkimjeonjeoni.domain.conversation.controller;

import static com.kimkimkimjeonjeoni.domain.conversation.controller.ValidationMessage.*;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.response.SliceResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.AdminConversationSearchCond;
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
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping("/admin/conversations")
public class AdminConversationController {

	private final ConversationService conversationService;
	private final ConversationMessageService messageService;

	@GetMapping("/{conversationId}")
	public ResponseEntity<ConversationDetailResponse> findConversation(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Positive(message = CONVERSATION_ID_POSITIVE)
		@PathVariable
		Long conversationId) {
		return ResponseEntity.ok().body(
			conversationService.findConversation(conversationId, authUser.getId(), SenderType.ADMIN));
	}

	@GetMapping
	public ResponseEntity<PageResponse<ConversationSummaryResponse>> findConversationList(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@ModelAttribute
		AdminConversationSearchCond searchCond) {
		return ResponseEntity.ok().body(
			conversationService.findAdminConversationList(authUser.getId(), searchCond));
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
		@RequestParam(defaultValue = "20")
		int size) {
		return ResponseEntity.ok().body(
			messageService.findConversationMessageList(conversationId, authUser.getId(), SenderType.ADMIN, before,
				size));
	}

	@PostMapping("/{conversationId}/assign")
	public ResponseEntity<ConversationDetailResponse> assignAdmin(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Positive(message = CONVERSATION_ID_POSITIVE)
		@PathVariable
		Long conversationId) {
		return ResponseEntity.ok().body(
			conversationService.assignAdmin(conversationId, authUser.getId()));
	}

	@PostMapping("/{conversationId}/release")
	public ResponseEntity<Void> releaseAdmin(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Positive(message = CONVERSATION_ID_POSITIVE)
		@PathVariable
		Long conversationId) {
		conversationService.releaseAdmin(conversationId, authUser.getId());
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/{conversationId}/close")
	public ResponseEntity<Void> closeConversation(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Positive(message = CONVERSATION_ID_POSITIVE)
		@PathVariable
		Long conversationId) {
		conversationService.closeConversation(conversationId, authUser.getId());
		return ResponseEntity.noContent().build();
	}
}
