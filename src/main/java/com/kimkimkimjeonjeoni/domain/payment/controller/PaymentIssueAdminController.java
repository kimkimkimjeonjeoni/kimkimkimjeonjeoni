package com.kimkimkimjeonjeoni.domain.payment.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.adminlog.annotation.AdminLog;
import com.kimkimkimjeonjeoni.domain.payment.dto.request.PaymentIssueCloseRequest;
import com.kimkimkimjeonjeoni.domain.payment.dto.response.PaymentIssueResponse;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueStatus;
import com.kimkimkimjeonjeoni.domain.payment.facade.PaymentIssueAdminFacade;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 권한: SUPER, OPERATOR 만 가능
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/payment-issues")
public class PaymentIssueAdminController {

	private final PaymentIssueAdminFacade paymentIssueAdminFacade;

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<PaymentIssueResponse>>> findPaymentIssueList(
		@RequestParam(defaultValue = "OPEN")
		PaymentIssueStatus status,
		@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC)
		Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.ok(paymentIssueAdminFacade.findPaymentIssueList(status, pageable)));
	}

	@PostMapping("/{issueId}/retry")
	@AdminLog(action = "PAYMENT_ISSUE_RETRY", targetType = "PAYMENT_ISSUE", targetIdParam = "issueId")
	public ResponseEntity<ApiResponse<PaymentIssueResponse>> retryPaymentIssue(
		@PathVariable
		Long issueId) {
		return ResponseEntity.ok(ApiResponse.ok(paymentIssueAdminFacade.retryPaymentIssue(issueId)));
	}

	@PatchMapping("/{issueId}/close")
	@AdminLog(action = "PAYMENT_ISSUE_CLOSE", targetType = "PAYMENT_ISSUE", targetIdParam = "issueId")
	public ResponseEntity<ApiResponse<PaymentIssueResponse>> closePaymentIssue(
		@PathVariable
		Long issueId,
		@Valid
		@RequestBody
		PaymentIssueCloseRequest request) {
		return ResponseEntity.ok(ApiResponse.ok(paymentIssueAdminFacade.closePaymentIssue(issueId, request)));
	}
}
