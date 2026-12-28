package com.kimkimkimjeonjeoni.domain.seller.service;

import java.time.LocalDateTime;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.SellerErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerRejectRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerSuspendRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerApplicationListResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerApproveResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerRejectResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerSuspendResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerUnsuspendResponse;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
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

	// 입점 승인 (PENDING → APPROVED)
	// 승인과 반려가 동시에 들어와도 하나만 반영되도록 셀러 행을 잠그고 상태를 확인한다
	@Transactional
	public SellerApproveResponse approveSeller(Long sellerId) {
		Seller seller = sellerRepository.findByIdForUpdate(sellerId)
			.orElseThrow(() -> new BusinessException(SellerErrorCode.SELLER_NOT_FOUND));
		seller.approve(LocalDateTime.now());
		return SellerApproveResponse.from(seller);
	}

	// 입점 반려 (PENDING → REJECTED)
	// 승인과 같은 락을 써서, 동시에 들어온 승인, 반려 중 하나만 반영된다
	@Transactional
	public SellerRejectResponse rejectSeller(Long sellerId, SellerRejectRequest request) {
		Seller seller = sellerRepository.findByIdForUpdate(sellerId)
			.orElseThrow(() -> new BusinessException(SellerErrorCode.SELLER_NOT_FOUND));
		seller.reject(request.getReason());
		return SellerRejectResponse.from(seller);
	}

	// 셀러 정지 (APPROVED → SUSPENDED)
	// 정지와 해제가 동시에 들어와도 하나만 반영되도록 승인·반려와 같은 락을 쓴다
	@Transactional
	public SellerSuspendResponse suspendSeller(Long sellerId, SellerSuspendRequest request) {
		Seller seller = sellerRepository.findByIdForUpdate(sellerId)
			.orElseThrow(() -> new BusinessException(SellerErrorCode.SELLER_NOT_FOUND));
		seller.suspend(request.getReason());
		return SellerSuspendResponse.from(seller);
	}

	// 셀러 정지 해제 (SUSPENDED → APPROVED)
	@Transactional
	public SellerUnsuspendResponse unsuspendSeller(Long sellerId) {
		Seller seller = sellerRepository.findByIdForUpdate(sellerId)
			.orElseThrow(() -> new BusinessException(SellerErrorCode.SELLER_NOT_FOUND));
		seller.unsuspend();
		return SellerUnsuspendResponse.from(seller);
	}
}
