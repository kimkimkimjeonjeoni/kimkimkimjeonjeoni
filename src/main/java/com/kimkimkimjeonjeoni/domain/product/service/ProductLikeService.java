package com.kimkimkimjeonjeoni.domain.product.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.domain.product.dto.response.ProductLikeResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.ProductLike;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductLikeRepository;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductLikeService {

	private final ProductRepository productRepository;
	private final ProductLikeRepository productLikeRepository;

	// 좋아요 기록을 먼저 저장하고 성공했을 때만 좋아요 수를 늘린다
	@Transactional
	public ProductLikeResponse likeProduct(Long customerId, Long productId) {
		// 승인 전·반려·삭제된 상품은 고객에게 없는 상품과 같다
		if (productRepository.findByIdAndStatusAndDeletedAtIsNull(productId, ProductStatus.APPROVED).isEmpty()) {
			throw new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND);
		}
		if (productLikeRepository.existsByCustomerIdAndProductId(customerId, productId)) {
			throw new BusinessException(ProductErrorCode.PRODUCT_LIKE_ALREADY_EXISTS);
		}
		// 위 확인을 동시에 통과한 중복 요청은 (customer_id, product_id) 유니크 제약이 막는다
		try {
			productLikeRepository.saveAndFlush(ProductLike.create(customerId, productId));
		} catch (DataIntegrityViolationException exception) {
			throw new BusinessException(ProductErrorCode.PRODUCT_LIKE_ALREADY_EXISTS);
		}
		// 처음 확인한 뒤에 상품이 삭제되거나 승인이 풀렸으면 늘어난 행이 없다. 예외를 던져 위에서 저장한 기록도 롤백한다
		if (productRepository.increaseLikeCount(productId) == 0) {
			throw new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND);
		}
		return ProductLikeResponse.of(productId, true, productRepository.findLikeCountById(productId));
	}

	// 상품이 나중에 삭제되거나 승인이 바뀌어도 자기 좋아요는 취소할 수 있게 상품 상태는 보지 않는다
	@Transactional
	public ProductLikeResponse unlikeProduct(Long customerId, Long productId) {
		if (productLikeRepository.deleteByCustomerIdAndProductId(customerId, productId) == 0) {
			throw new BusinessException(ProductErrorCode.PRODUCT_LIKE_NOT_FOUND);
		}
		productRepository.decreaseLikeCount(productId);
		return ProductLikeResponse.of(productId, false, productRepository.findLikeCountById(productId));
	}
}
