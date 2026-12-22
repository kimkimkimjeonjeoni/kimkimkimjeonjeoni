package com.kimkimkimjeonjeoni.domain.product.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductRejectRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.AdminProductResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminProductService {

	private final ProductRepository productRepository;

	// status 가 null 이면 전체 상태를 조회한다 (심사 대기 목록은 status=PENDING)
	public PageResponse<AdminProductResponse> findProductList(ProductStatus status, Pageable pageable) {
		Page<Product> products = status == null
			? productRepository.findAllByDeletedAtIsNull(pageable)
			: productRepository.findAllByStatusAndDeletedAtIsNull(status, pageable);
		return PageResponse.from(products, AdminProductResponse::from);
	}

	@Transactional
	public AdminProductResponse approveProduct(Long productId) {
		Product product = findPendingProduct(productId);
		product.approve();
		return AdminProductResponse.from(product);
	}

	@Transactional
	public AdminProductResponse rejectProduct(Long productId, ProductRejectRequest request) {
		Product product = findPendingProduct(productId);
		product.reject(request.getReason());
		return AdminProductResponse.from(product);
	}

	// 승인 대기 상품만 심사한다. 반려된 상품은 셀러가 수정해 다시 승인 대기가 된 뒤에 심사한다
	private Product findPendingProduct(Long productId) {
		Product product = productRepository.findByIdAndDeletedAtIsNull(productId)
			.orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));
		if (!product.isPending()) {
			throw new BusinessException(ProductErrorCode.PRODUCT_NOT_PENDING);
		}
		return product;
	}
}
