package com.kimkimkimjeonjeoni.domain.product.service;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CategoryErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.category.entity.Category;
import com.kimkimkimjeonjeoni.domain.category.repository.CategoryRepository;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductCreateRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductStockUpdateRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductUpdateRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.SellerProductResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.product.repository.SellerBrandRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SellerProductService {

	private final ProductRepository productRepository;
	private final CategoryRepository categoryRepository;
	private final SellerBrandRepository sellerBrandRepository;

	// status 가 null 이면 전체 상태를 조회한다
	public PageResponse<SellerProductResponse> findMyProductList(Long sellerId, ProductStatus status,
		Pageable pageable) {
		Page<Product> products = status == null
			? productRepository.findAllBySellerIdAndDeletedAtIsNull(sellerId, pageable)
			: productRepository.findAllBySellerIdAndStatusAndDeletedAtIsNull(sellerId, status, pageable);
		return PageResponse.from(products, SellerProductResponse::from);
	}

	// 등록된 상품은 승인 대기(PENDING) 상태로 시작한다
	@Transactional
	public SellerProductResponse createProduct(Long sellerId, ProductCreateRequest request) {
		validateLeafCategory(request.getCategoryId());
		Long brandId = sellerBrandRepository.findBrandIdBySellerId(sellerId)
			.orElseThrow(() -> new BusinessException(ProductErrorCode.SELLER_BRAND_NOT_FOUND));

		Product product = Product.create(sellerId, brandId, request.getCategoryId(), request.getName(),
			request.getPrice(), request.getDescription(), request.getStock(), request.getThumbnailUrl());
		return SellerProductResponse.from(productRepository.save(product));
	}

	@Transactional
	public SellerProductResponse updateProduct(Long sellerId, Long productId, ProductUpdateRequest request) {
		Product product = findMyProduct(sellerId, productId);
		validateLeafCategory(request.getCategoryId());

		product.update(request.getName(), request.getDescription(), request.getCategoryId(),
			request.getThumbnailUrl());
		return SellerProductResponse.from(product);
	}

	@Transactional
	public SellerProductResponse updateProductStock(Long sellerId, Long productId,
		ProductStockUpdateRequest request) {
		// 주문의 재고 차감과 동시에 일어날 수 있어서 비관적 락으로 행을 잠근 뒤 수정한다
		Product product = filterMyProduct(productRepository.findByIdForUpdate(productId), sellerId);
		// 락은 순서만 세울 뿐 예전 값으로 덮어쓰는 것은 막지 못하므로, 셀러가 본 재고와 같은지 확인한다
		if (product.getStock() != request.getCurrentStock()) {
			throw new BusinessException(ProductErrorCode.PRODUCT_STOCK_CHANGED);
		}

		product.updatePriceAndStock(request.getPrice(), request.getStock());
		return SellerProductResponse.from(product);
	}

	@Transactional
	public void removeProduct(Long sellerId, Long productId) {
		Product product = findMyProduct(sellerId, productId);
		product.remove();
	}

	// 다른 셀러의 상품은 존재 여부를 숨기기 위해 없는 상품과 같은 404로 응답한다
	private Product findMyProduct(Long sellerId, Long productId) {
		return filterMyProduct(productRepository.findByIdAndDeletedAtIsNull(productId), sellerId);
	}

	private Product filterMyProduct(Optional<Product> product, Long sellerId) {
		return product.filter(found -> found.isOwnedBy(sellerId))
			.orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));
	}

	private void validateLeafCategory(Long categoryId) {
		Category category = categoryRepository.findById(categoryId)
			.orElseThrow(() -> new BusinessException(CategoryErrorCode.CATEGORY_NOT_FOUND));
		if (!category.isLeaf()) {
			throw new BusinessException(ProductErrorCode.PRODUCT_CATEGORY_NOT_LEAF);
		}
	}
}
