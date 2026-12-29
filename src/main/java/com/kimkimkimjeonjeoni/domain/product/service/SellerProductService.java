package com.kimkimkimjeonjeoni.domain.product.service;

import org.springframework.context.ApplicationEventPublisher;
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
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductPriceUpdateRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductStockUpdateRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductUpdateRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.SellerProductResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.event.ProductChangedEvent;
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
	private final ApplicationEventPublisher eventPublisher;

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
		Product product = findMyProductForUpdate(sellerId, productId);
		validateLeafCategory(request.getCategoryId());

		product.update(request.getName(), request.getDescription(), request.getCategoryId(),
			request.getThumbnailUrl());
		eventPublisher.publishEvent(new ProductChangedEvent());
		return SellerProductResponse.from(product);
	}

	// 가격은 주문이 바꾸지 않으므로 재고와 달리 현재 값을 비교하지 않고 바로 반영한다
	@Transactional
	public SellerProductResponse updateProductPrice(Long sellerId, Long productId,
		ProductPriceUpdateRequest request) {
		Product product = findMyProductForUpdate(sellerId, productId);
		product.updatePrice(request.getPrice());
		eventPublisher.publishEvent(new ProductChangedEvent());
		return SellerProductResponse.from(product);
	}

	@Transactional
	public SellerProductResponse updateProductStock(Long sellerId, Long productId,
		ProductStockUpdateRequest request) {
		Product product = findMyProductForUpdate(sellerId, productId);
		// 락은 순서만 세울 뿐 예전 값으로 덮어쓰는 것은 막지 못하므로, 셀러가 본 재고와 같은지 확인한다
		if (product.getStock() != request.getCurrentStock()) {
			throw new BusinessException(ProductErrorCode.PRODUCT_STOCK_CHANGED);
		}

		boolean wasSoldOut = product.isSoldOut();
		product.updateStock(request.getStock());
		// 검색 결과에는 재고 수량이 아니라 품절 여부만 보이므로, 품절 여부가 바뀔 때만 캐시를 지운다
		if (wasSoldOut != product.isSoldOut()) {
			eventPublisher.publishEvent(new ProductChangedEvent());
		}
		return SellerProductResponse.from(product);
	}

	@Transactional
	public void removeProduct(Long sellerId, Long productId) {
		Product product = findMyProductForUpdate(sellerId, productId);
		product.remove();
		eventPublisher.publishEvent(new ProductChangedEvent());
	}

	// 다른 셀러의 상품은 존재 여부를 숨기기 위해 없는 상품과 같은 404로 응답한다
	// 수정하면 재고와 승인 상태까지 함께 저장되므로, 그 사이의 주문 차감이나 심사 결과를 덮어쓰지 않도록 행을 잠근다
	private Product findMyProductForUpdate(Long sellerId, Long productId) {
		return productRepository.findByIdForUpdate(productId)
			.filter(found -> found.isOwnedBy(sellerId))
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
