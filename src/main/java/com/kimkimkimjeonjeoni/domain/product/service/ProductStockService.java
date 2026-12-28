package com.kimkimkimjeonjeoni.domain.product.service;

import java.util.Map;
import java.util.TreeMap;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.domain.product.event.ProductChangedEvent;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

// 주문에서 쓰는 재고 차감·복구
// MANDATORY: 주문의 트랜잭션 안에서만 호출할 수 있다. 주문 저장이 실패하면 재고도 함께 롤백되어야 하기 때문이다
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class ProductStockService {

	private final ProductRepository productRepository;
	private final ApplicationEventPublisher eventPublisher;

	// 한 상품이라도 재고가 부족하면 예외를 던져 주문 전체를 롤백한다
	public void decreaseStockList(Map<Long, Integer> quantities) {
		sortByProductId(quantities).forEach((productId, quantity) -> {
			validateQuantity(quantity);
			if (productRepository.decreaseStock(productId, quantity) == 0) {
				throw new BusinessException(findDecreaseFailure(productId));
			}
			// 차감한 뒤 재고가 0이면 방금 품절된 것이므로 검색 캐시를 지운다
			if (productRepository.findStockById(productId) == 0) {
				eventPublisher.publishEvent(new ProductChangedEvent());
			}
		});
	}

	public void restoreStockList(Map<Long, Integer> quantities) {
		sortByProductId(quantities).forEach((productId, quantity) -> {
			validateQuantity(quantity);
			if (productRepository.restoreStock(productId, quantity) == 0) {
				throw new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND);
			}
			// 복구한 뒤 재고가 복구한 수량과 같으면 직전 재고가 0이었으므로, 방금 품절이 풀린 것이다
			if (productRepository.findStockById(productId) == quantity) {
				eventPublisher.publishEvent(new ProductChangedEvent());
			}
		});
	}

	// 주문마다 잠그는 순서가 다르면 서로의 락을 기다리는 데드락이 생기므로, 항상 상품 id 순서로 처리한다
	private Map<Long, Integer> sortByProductId(Map<Long, Integer> quantities) {
		return new TreeMap<>(quantities);
	}

	// 수량이 음수면 차감할 때 재고가 거꾸로 늘어나므로 막는다
	private void validateQuantity(int quantity) {
		if (quantity <= 0) {
			throw new IllegalArgumentException("재고를 바꿀 수량은 1개 이상이어야 합니다: " + quantity);
		}
	}

	private ProductErrorCode findDecreaseFailure(Long productId) {
		return productRepository.findApprovedIdForShare(productId).isPresent()
			? ProductErrorCode.PRODUCT_OUT_OF_STOCK
			: ProductErrorCode.PRODUCT_NOT_FOUND;
	}
}
