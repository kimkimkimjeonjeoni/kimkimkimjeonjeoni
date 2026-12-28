package com.kimkimkimjeonjeoni.domain.product.service;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductApproveRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductRejectRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.AdminProductResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.entity.ProductReviewHistory;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.event.ProductChangedEvent;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductReviewHistoryRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminProductService {

	private final ProductRepository productRepository;
	private final ProductReviewHistoryRepository productReviewHistoryRepository;
	private final ApplicationEventPublisher eventPublisher;

	public PageResponse<AdminProductResponse> findProductList(ProductStatus status, Pageable pageable) {
		Page<Product> products = productRepository.findAllByStatusAndDeletedAtIsNull(status, pageable);
		return PageResponse.from(products, AdminProductResponse::from);
	}

	// 상태 변경과 심사 이력 저장은 한 트랜잭션이라 둘 중 하나만 반영되는 일은 없다
	@Transactional
	public AdminProductResponse approveProduct(Long adminId, Long productId, ProductApproveRequest request) {
		Product product = findReviewableProduct(productId, request.getContentVersion());
		product.approve();
		productReviewHistoryRepository.save(ProductReviewHistory.approved(productId, adminId));
		eventPublisher.publishEvent(new ProductChangedEvent());
		return AdminProductResponse.from(product);
	}

	@Transactional
	public AdminProductResponse rejectProduct(Long adminId, Long productId, ProductRejectRequest request) {
		Product product = findReviewableProduct(productId, request.getContentVersion());
		product.reject(request.getReason());
		productReviewHistoryRepository.save(ProductReviewHistory.rejected(productId, adminId, request.getReason()));
		return AdminProductResponse.from(product);
	}

	// 승인 대기 상품만 심사한다. 반려된 상품은 셀러가 수정해 다시 승인 대기가 된 뒤에 심사한다
	// 확인한 직후에 셀러가 내용을 바꾸는 틈이 없도록, 행을 잠근 뒤 관리자가 본 버전과 비교한다
	private Product findReviewableProduct(Long productId, int contentVersion) {
		Product product = productRepository.findByIdForUpdate(productId)
			.orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));
		if (!product.isPending()) {
			throw new BusinessException(ProductErrorCode.PRODUCT_NOT_PENDING);
		}
		if (product.getContentVersion() != contentVersion) {
			throw new BusinessException(ProductErrorCode.PRODUCT_CONTENT_CHANGED);
		}
		return product;
	}
}
