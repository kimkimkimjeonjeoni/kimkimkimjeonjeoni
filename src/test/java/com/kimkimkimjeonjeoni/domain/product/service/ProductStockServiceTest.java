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

import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductStockServiceTest {

	@Mock
	private ProductRepository productRepository;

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
}
