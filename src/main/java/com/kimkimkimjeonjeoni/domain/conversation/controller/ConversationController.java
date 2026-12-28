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
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.ConversationCreateRequest;
import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.ConversationDetailResponse;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SenderType;
import com.kimkimkimjeonjeoni.domain.conversation.service.ConversationService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/conversations")
@PreAuthorize("hasRole('CUSTOMER')")
public class ConversationController {
	private final ConversationService conversationService;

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
}
