package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.*;

import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimkimkimjeonjeoni.common.config.CacheConfig;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductPriceUpdateRequest;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

// 실제 MySQL 과 Redis 가 필요하다: docker compose up -d mysql redis 후 실행
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
class ProductSearchCacheEvictTest {

	private static final Long SELLER_ID = 1L;
	private static final String CACHE_KEY = CacheConfig.PRODUCT_SEARCH + "::evict-test";

	@Autowired
	private SellerProductService sellerProductService;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private StringRedisTemplate redisTemplate;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Autowired
	private ProductStockService productStockService;

	private TransactionTemplate transaction;
	private Long productId;

	@BeforeEach
	void setUp() {
		transaction = new TransactionTemplate(transactionManager);
		productId = productRepository.save(
			Product.create(SELLER_ID, 10L, 3L, "청바지", 5_000L, "설명", 10, "thumb.png")).getId();
		saveCache();
	}

	@AfterEach
	void tearDown() {
		productRepository.deleteById(productId);
		redisTemplate.delete(CACHE_KEY);
	}

	@Test
	@DisplayName("가격을 바꾸면 커밋되기 전에는 캐시가 남아 있고, 커밋된 뒤에 지워진다")
	void updateProductPrice_evictsCacheAfterCommit() {
		transaction.executeWithoutResult(status -> {
			sellerProductService.updateProductPrice(SELLER_ID, productId, priceRequest(10_000L));
			assertThat(redisTemplate.hasKey(CACHE_KEY)).isTrue();
		});

		await().atMost(Duration.ofSeconds(5)).until(() -> !redisTemplate.hasKey(CACHE_KEY));
	}

	@Test
	@DisplayName("가격 변경이 롤백되면 캐시를 지우지 않는다")
	void updateProductPrice_rollback_keepsCache() {
		transaction.executeWithoutResult(status -> {
			sellerProductService.updateProductPrice(SELLER_ID, productId, priceRequest(10_000L));
			status.setRollbackOnly();
		});

		assertThat(redisTemplate.hasKey(CACHE_KEY)).isTrue();
	}

	@Test
	@DisplayName("주문으로 품절되거나 취소로 품절이 풀릴 때만 캐시가 지워진다")
	void orderAndCancel_evictCacheOnlyWhenSoldOutChanges() {
		Product product = productRepository.findById(productId).orElseThrow();
		product.approve();
		productRepository.save(product);

		order(9);
		await().during(Duration.ofMillis(500)).until(() -> redisTemplate.hasKey(CACHE_KEY));

		order(1);
		await().atMost(Duration.ofSeconds(5)).until(() -> !redisTemplate.hasKey(CACHE_KEY));

		saveCache();
		transaction.executeWithoutResult(status -> productStockService.restoreStockList(Map.of(productId, 1)));
		await().atMost(Duration.ofSeconds(5)).until(() -> !redisTemplate.hasKey(CACHE_KEY));
	}

	private void order(int quantity) {
		transaction.executeWithoutResult(
			status -> productStockService.decreaseStockList(Map.of(productId, quantity)));
	}

	private void saveCache() {
		redisTemplate.opsForValue().set(CACHE_KEY, "이전 검색 결과", Duration.ofMinutes(1));
	}

	private ProductPriceUpdateRequest priceRequest(long price) {
		ProductPriceUpdateRequest request = new ProductPriceUpdateRequest();
		ReflectionTestUtils.setField(request, "price", price);
		return request;
	}
}
