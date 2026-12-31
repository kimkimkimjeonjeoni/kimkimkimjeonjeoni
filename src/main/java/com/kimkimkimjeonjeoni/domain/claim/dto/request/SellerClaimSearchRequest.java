package com.kimkimkimjeonjeoni.domain.claim.dto.request;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;

@Getter
public class SellerClaimSearchRequest {

	private static final int DEFAULT_PAGE = 0;
	private static final int DEFAULT_SIZE = 10;

	@Min(value = 0, message = "페이지는 {value} 이상이어야 합니다.")
	private final Integer page;

	@Min(value = 1, message = "개수는 {value}개 이상이어야 합니다.")
	@Max(value = 50, message = "개수는 {value}개 이하여야 합니다.")
	private final Integer size;

	private final ClaimType claimType;

	private final ClaimStatus status;

	public SellerClaimSearchRequest(Integer page, Integer size, ClaimType claimType, ClaimStatus status) {
		this.page = (page == null) ? DEFAULT_PAGE : page;
		this.size = (size == null) ? DEFAULT_SIZE : size;
		this.claimType = claimType;
		this.status = status;
	}

	// 최신순, 요청 시각이 같으면 id 로 순서를 고정한다
	public Pageable toPageable() {
		return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
	}
}
