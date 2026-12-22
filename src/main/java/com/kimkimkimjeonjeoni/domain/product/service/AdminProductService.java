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
import com.kimkimkimjeonjeoni.domain.product.entity.ProductReviewHistory;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductReviewHistoryRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminProductService {

	private final ProductRepository productRepository;
	private final ProductReviewHistoryRepository productReviewHistoryRepository;

	public PageResponse<AdminProductResponse> findProductList(ProductStatus status, Pageable pageable) {
		Page<Product> products = productRepository.findAllByStatusAndDeletedAtIsNull(status, pageable);
		return PageResponse.from(products, AdminProductResponse::from);
	}

	// 상태 변경과 심사 이력 저장은 한 트랜잭션이라 둘 중 하나만 반영되는 일은 없다
	@Transactional
	public AdminProductResponse approveProduct(Long adminId, Long productId) {
		Product product = findPendingProduct(productId);
		product.approve();
		productReviewHistoryRepository.save(ProductReviewHistory.approved(productId, adminId));
		return AdminProductResponse.from(product);
	}

	@Transactional
	public AdminProductResponse rejectProduct(Long adminId, Long productId, ProductRejectRequest request) {
		Product product = findPendingProduct(productId);
		product.reject(request.getReason());
		productReviewHistoryRepository.save(ProductReviewHistory.rejected(productId, adminId, request.getReason()));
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
