package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductStockUpdateRequest;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

// 실제 MySQL 이 필요하다: docker compose up -d mysql redis 후 실행
// 여러 트랜잭션이 필요해 롤백할 수 없으므로, 만든 상품은 테스트가 끝나면 직접 지운다
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
class ProductStockUpdateConcurrencyTest {

	private static final Long SELLER_ID = 9_000_001L;

	@Autowired
	private SellerProductService sellerProductService;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PlatformTransactionManager transactionManager;

	private Long productId;

	@BeforeEach
	void setUp() {
		productId = productRepository
			.save(Product.create(SELLER_ID, 1L, 1L, "재고동시성테스트", 19000, "설명", 10, null)).getId();
	}

	@AfterEach
	void tearDown() {
		productRepository.deleteById(productId);
	}

	@Test
	@DisplayName("셀러가 재고 10을 보고 15로 수정하는 사이 주문이 3개를 차감하면, 덮어쓰지 않고 409를 던진다")
	void updateProductStock_duringOrderDeduction_doesNotOverwrite() {
		CompletableFuture<?> sellerUpdate = new TransactionTemplate(transactionManager).execute(status -> {
			// 주문이 행을 잠그고 재고를 차감했지만 아직 커밋하지 않은 상태
			jdbcTemplate.update("update products set stock = stock - 3 where id = ?", productId);
			CompletableFuture<?> future = CompletableFuture
				.supplyAsync(() -> sellerProductService.updateProductStock(SELLER_ID, productId, request()));
			// 셀러의 수정은 주문이 끝날 때까지 락을 기다린다
			assertThatThrownBy(() -> future.get(1, TimeUnit.SECONDS))
				.isInstanceOf(java.util.concurrent.TimeoutException.class);
			return future;
		});

		assertThatThrownBy(() -> sellerUpdate.get(10, TimeUnit.SECONDS)).cause()
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_STOCK_CHANGED);
		assertThat(productRepository.findById(productId).orElseThrow().getStock()).isEqualTo(7);
	}

	private ProductStockUpdateRequest request() {
		ProductStockUpdateRequest request = new ProductStockUpdateRequest();
		ReflectionTestUtils.setField(request, "price", 19000L);
		ReflectionTestUtils.setField(request, "currentStock", 10);
		ReflectionTestUtils.setField(request, "stock", 15);
		return request;
	}
}
