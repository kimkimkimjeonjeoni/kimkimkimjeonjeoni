package com.kimkimkimjeonjeoni.domain.brand.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.BrandErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.brand.dto.request.BrandCreateRequest;
import com.kimkimkimjeonjeoni.domain.brand.dto.response.BrandDetailResponse;
import com.kimkimkimjeonjeoni.domain.brand.dto.response.BrandResponse;
import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BrandService {

	private final BrandRepository brandRepository;

	// 브랜드 목록 조회
	public PageResponse<BrandResponse> getBrands(Pageable pageable) {
		Page<Brand> page = brandRepository.findAllByDeletedAtIsNull(pageable);
		return PageResponse.from(page, BrandResponse::from);
	}

	// 브랜드 단건 조회
	// 상품 도메인 조회 메서드 연결 시 여기서 브랜드 소속 상품 목록을 함께 조합
	public BrandDetailResponse getBrandDetail(Long brandId) {
		Brand brand = findActiveBrand(brandId);
		return BrandDetailResponse.from(brand);
	}

	// 브랜드 생성
	@Transactional
	public BrandResponse createBrand(Long sellerId, BrandCreateRequest request) {
		String normalizedName = request.getName().trim();
		validateDuplicateNameForCreate(normalizedName);
		validateSellerBrandLimit(sellerId);

		Brand brand = Brand.create(normalizedName, sellerId);
		Brand saved = brandRepository.save(brand);
		return BrandResponse.from(saved);
	}

	@Transactional
	public void deleteBrand(Long sellerId, Long brandId) {
		Brand brand = brandRepository.findByIdAndDeletedAtIsNull(brandId)
			.orElseThrow(() -> new BusinessException(BrandErrorCode.BRAND_NOT_FOUND));

		if (!brand.getSellerId().equals(sellerId)) {
			throw new BusinessException(BrandErrorCode.BRAND_FORBIDDEN);
		}

		brand.softDelete();
	}

	// 삭제되지 않고 Not Null인 브랜드 조회
	private Brand findActiveBrand(Long brandId) {
		return brandRepository.findByIdAndDeletedAtIsNull(brandId)
			.orElseThrow(() -> new BusinessException(BrandErrorCode.BRAND_NOT_FOUND));
	}

	// 생성시 중복 브랜드명 검증(+ 과거 삭제된 브랜드명까지 고려)
	private void validateDuplicateNameForCreate(String name) {
		if (brandRepository.countByNameIncludingDeleted(name) > 0) {
			throw new BusinessException(BrandErrorCode.DUPLICATE_BRAND_NAME);
		}
	}

	private void validateSellerBrandLimit(Long sellerId) {
		if (brandRepository.existsBySellerIdAndDeletedAtIsNull(sellerId)) {
			throw new BusinessException(BrandErrorCode.BRAND_ALREADY_EXISTS);
		}
	}
}
