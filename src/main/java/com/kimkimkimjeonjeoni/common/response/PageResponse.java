package com.kimkimkimjeonjeoni.common.response;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

import com.fasterxml.jackson.annotation.JsonCreator;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// @JsonCreator: Redis 캐시에 저장한 JSON 을 다시 객체로 만들 때 이 생성자를 쓴다
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE, onConstructor_ = @JsonCreator)
public class PageResponse<T> {

	private final List<T> content;
	private final int currentPage;
	private final int pageSize;
	private final int totalPages;
	private final long totalElements;

	public static <T> PageResponse<T> from(Page<T> page) {
		return new PageResponse<>(
			page.getContent(),
			page.getNumber(),
			page.getSize(),
			page.getTotalPages(),
			page.getTotalElements());
	}

	public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
		return from(page.map(mapper));
	}
}
