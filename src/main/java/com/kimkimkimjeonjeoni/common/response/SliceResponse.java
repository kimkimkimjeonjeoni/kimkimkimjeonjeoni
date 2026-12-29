package com.kimkimkimjeonjeoni.common.response;

import java.util.List;

import org.springframework.data.domain.Slice;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 커서 기반 페이징 응답
// 클라에서 다음 페이지 조회 시 content 마지막 요소의 커서를 기반으로 조회
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SliceResponse<T> {
	private final List<T> content;
	private final boolean hasNext;

	public static <T> SliceResponse<T> from(Slice<T> slice) {
		return new SliceResponse<>(slice.getContent(), slice.hasNext());
	}
}
