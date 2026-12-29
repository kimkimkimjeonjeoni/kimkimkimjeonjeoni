package com.kimkimkimjeonjeoni.domain.conversation.dto.conversation;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.kimkimkimjeonjeoni.domain.conversation.enums.ConversationStatus;
import com.kimkimkimjeonjeoni.domain.conversation.enums.InquiryType;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.Getter;

@Getter
public class AdminConversationSearchCond {

	private final ConversationStatus status;
	private final InquiryType inquiryType;
	private final LocalDateTime from;
	private final LocalDateTime to; // 다음날 0시 (미만 비교)
	private final String customerKeyword; // 이름, 이메일

	@Min(value = 0, message = "page는 {value} 이상이어야 합니다.")
	private final Integer page;

	@Positive(message = "size는 양수여야 합니다.")
	@Max(value = 100, message = "size는 {value} 이하여야 합니다.")
	private final Integer size;

	// 전처리를 위해 예외적으로 @NoArgsConstructor(코드 컨벤션)가 아닌 전체 생성자 사용
	public AdminConversationSearchCond(ConversationStatus status, InquiryType inquiryType,
		LocalDate from, LocalDate to, String customerKeyword, Integer page, Integer size) {

		this.status = (status == null) ? ConversationStatus.WAITING : status; // null 불가
		this.inquiryType = inquiryType;
		this.from = (from == null) ? null : from.atStartOfDay();
		this.to = (to == null) ? null : to.plusDays(1L).atStartOfDay();
		this.customerKeyword = (customerKeyword == null || customerKeyword.isBlank()) ? null : customerKeyword;
		this.page = (page == null) ? 0 : page;
		this.size = (size == null) ? 20 : size;
	}

	public Pageable toPageable() {
		return PageRequest.of(page, size);
	}
}
