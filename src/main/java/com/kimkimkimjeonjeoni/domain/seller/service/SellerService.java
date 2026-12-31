package com.kimkimkimjeonjeoni.domain.seller.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.SellerErrorCode;
import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerMeUpdateRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerMeResponse;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SellerService {

	private final SellerRepository sellerRepository;
	private final BrandRepository brandRepository;

	// 내 정보 조회: 셀러 정보 + 내 브랜드 (브랜드를 아직 만들지 않았으면 null)
	public SellerMeResponse findMe(Long sellerId) {
		Seller seller = sellerRepository.findById(sellerId)
			.orElseThrow(() -> new BusinessException(SellerErrorCode.SELLER_NOT_FOUND));

		return SellerMeResponse.of(seller, findMyBrand(sellerId));
	}

	// 내 정보 수정: 보낸 필드만 바꾼다
	@Transactional
	public SellerMeResponse updateMe(Long sellerId, SellerMeUpdateRequest request) {

		// 1. 셀러 행을 잠그고 읽는다 (동시에 커밋된 관리자 정지를 읽기 전 상태로 덮어쓰지 않도록)
		Seller seller = sellerRepository.findByIdForUpdate(sellerId)
			.orElseThrow(() -> new BusinessException(SellerErrorCode.SELLER_NOT_FOUND));

		// 2. 이메일을 다른 값으로 바꿀 때만 중복 확인
		String email = request.getEmail();
		if (email != null && !email.equals(seller.getEmail()) && sellerRepository.existsByEmail(email)) {
			throw new BusinessException(SellerErrorCode.DUPLICATE_EMAIL);
		}

		// 3. 수정
		seller.updateInfo(email, request.getOwnerName(), request.getOwnerPhone(), request.getBusinessAddress());

		return SellerMeResponse.of(seller, findMyBrand(sellerId));
	}

	// 내 브랜드 (아직 만들지 않았거나 삭제됐으면 null)
	private Brand findMyBrand(Long sellerId) {
		return brandRepository.findBySellerId(sellerId)
			.filter(found -> !found.isDeleted())
			.orElse(null);
	}
}
