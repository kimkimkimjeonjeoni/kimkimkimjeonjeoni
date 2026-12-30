package com.kimkimkimjeonjeoni.domain.seller.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.SellerErrorCode;
import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;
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
		Brand brand = brandRepository.findBySellerId(sellerId)
			.filter(found -> !found.isDeleted())
			.orElse(null);

		return SellerMeResponse.of(seller, brand);
	}
}
