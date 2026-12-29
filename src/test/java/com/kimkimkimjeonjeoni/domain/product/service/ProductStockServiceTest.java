package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.domain.product.event.ProductChangedEvent;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductStockServiceTest {

	@Mock
	private ProductRepository productRepository;

	@Mock
	private ApplicationEventPublisher eventPublisher;

	@InjectMocks
	private ProductStockService productStockService;

	@Test
	@DisplayName("담긴 순서와 상관없이 상품 id 순서로 차감한다")
	void decreaseStockList_inProductIdOrder() {
		given(productRepository.decreaseStock(anyLong(), anyInt())).willReturn(1);
		Map<Long, Integer> quantities = new LinkedHashMap<>();
		quantities.put(2L, 3);
		quantities.put(1L, 4);

		productStockService.decreaseStockList(quantities);

		InOrder inOrder = inOrder(productRepository);
		inOrder.verify(productRepository).decreaseStock(1L, 4);
		inOrder.verify(productRepository).decreaseStock(2L, 3);
	}

	@Test
	@DisplayName("수량이 1보다 작으면 재고를 바꾸지 않고 예외를 던진다")
	void invalidQuantity_throws() {
		assertThatThrownBy(() -> productStockService.decreaseStockList(Map.of(1L, -1)))
			.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> productStockService.restoreStockList(Map.of(1L, 0)))
			.isInstanceOf(IllegalArgumentException.class);
		then(productRepository).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("없는 상품의 재고를 복구하면 예외를 던진다")
	void restoreStockList_notFound_throws() {
		given(productRepository.restoreStock(1L, 1)).willReturn(0);

		assertThatThrownBy(() -> productStockService.restoreStockList(Map.of(1L, 1)))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);
	}

	@Test
	@DisplayName("차감은 재고가 0이 됐을 때만 검색 캐시를 지우는 이벤트를 발행한다")
	void decreaseStockList_publishesEventOnlyWhenSoldOut() {
		given(productRepository.decreaseStock(1L, 2)).willReturn(1);
		given(productRepository.findStockById(1L)).willReturn(2, 0);

		productStockService.decreaseStockList(Map.of(1L, 2));
		then(eventPublisher).should(never()).publishEvent(new ProductChangedEvent());

		productStockService.decreaseStockList(Map.of(1L, 2));
		then(eventPublisher).should(times(1)).publishEvent(new ProductChangedEvent());
	}

	@Test
	@DisplayName("복구는 품절이 풀렸을 때만 검색 캐시를 지우는 이벤트를 발행한다")
	void restoreStockList_publishesEventOnlyWhenBackInStock() {
		given(productRepository.restoreStock(1L, 2)).willReturn(1);
		given(productRepository.findStockById(1L)).willReturn(5, 2);

		productStockService.restoreStockList(Map.of(1L, 2));
		then(eventPublisher).should(never()).publishEvent(new ProductChangedEvent());

		productStockService.restoreStockList(Map.of(1L, 2));
		then(eventPublisher).should(times(1)).publishEvent(new ProductChangedEvent());
	}
}
