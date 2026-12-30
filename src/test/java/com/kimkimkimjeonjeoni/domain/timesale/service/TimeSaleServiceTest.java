package com.kimkimkimjeonjeoni.domain.timesale.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;
import com.kimkimkimjeonjeoni.domain.timesale.dto.info.TimeSaleOrderInfo;
import com.kimkimkimjeonjeoni.domain.timesale.repository.TimeSaleProductRepository;
import com.kimkimkimjeonjeoni.domain.timesale.repository.TimeSaleRepository;

/**
 * 주문에 적용할 타임세일 선택 테스트
 */
@ExtendWith(MockitoExtension.class)
class TimeSaleServiceTest {

	@Mock
	private TimeSaleRepository timeSaleRepository;
	@Mock
	private TimeSaleProductRepository timeSaleProductRepository;
	@Mock
	private ProductRepository productRepository;
	@Mock
	private SellerRepository sellerRepository;
	@InjectMocks
	private TimeSaleService timeSaleService;

	@Test
	@DisplayName("타임세일이 겹치면 수량이 남은 세일 중 가장 싼 것을, 모두 품절이면 가장 싼 것을 고른다")
	void findInProgressTimeSaleMap_overlapping_prefersRemaining() {
		LocalDateTime now = LocalDateTime.now();
		List<Long> productIds = List.of(1L, 2L, 3L);
		given(timeSaleProductRepository.findInProgressListByProductIds(productIds, now)).willReturn(List.of(
			// 상품 1: 가장 싼 세일이 품절
			new TimeSaleOrderInfo(11L, 1L, 7_000L, 0),
			new TimeSaleOrderInfo(12L, 1L, 8_000L, 10),
			// 상품 2: 둘 다 수량이 남음
			new TimeSaleOrderInfo(21L, 2L, 8_000L, 10),
			new TimeSaleOrderInfo(22L, 2L, 7_000L, 1),
			// 상품 3: 둘 다 품절
			new TimeSaleOrderInfo(31L, 3L, 8_000L, 0),
			new TimeSaleOrderInfo(32L, 3L, 7_000L, 0)));

		Map<Long, TimeSaleOrderInfo> timeSales = timeSaleService.findInProgressTimeSaleMap(productIds, now);

		assertThat(timeSales.get(1L).getTimeSaleProductId()).isEqualTo(12L);
		assertThat(timeSales.get(2L).getTimeSaleProductId()).isEqualTo(22L);
		assertThat(timeSales.get(3L).getTimeSaleProductId()).isEqualTo(32L);
	}
}
