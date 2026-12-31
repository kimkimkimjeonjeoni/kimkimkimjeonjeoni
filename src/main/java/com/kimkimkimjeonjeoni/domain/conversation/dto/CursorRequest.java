package com.kimkimkimjeonjeoni.domain.conversation.dto;

import static com.kimkimkimjeonjeoni.domain.conversation.dto.ValidationMessage.*;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import lombok.Getter;

/** 커서 기반 목록 조회 요청 (메시지 목록, 고객 문의 목록) */
@Getter
public class CursorRequest {

	private static final int DEFAULT_SIZE = 20;

	@Positive(message = BEFORE_POSITIVE)
	private final Long before; // 첫 조회 시 null

	@Positive(message = SIZE_POSITIVE)
	@Max(value = 100, message = SIZE_MAX)
	private final int size;

	// 전처리를 위해 예외적으로 @NoArgsConstructor(코드 컨벤션)가 아닌 전체 생성자 사용
	public CursorRequest(Long before, Integer size) {
		this.before = before;
		this.size = (size == null) ? DEFAULT_SIZE : size;
	}
}
