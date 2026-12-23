package com.kimkimkimjeonjeoni.domain.seller.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerApplicationListResponse;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminSellerService {

	private final SellerRepository sellerRepository;

	// 입점 신청 목록 (상태별)
	public PageResponse<SellerApplicationListResponse> findSellerApplicationList(SellerStatus status,
		Pageable pageable) {
		return PageResponse.from(sellerRepository.findAllByStatus(status, pageable),
			SellerApplicationListResponse::from);
	}
}
