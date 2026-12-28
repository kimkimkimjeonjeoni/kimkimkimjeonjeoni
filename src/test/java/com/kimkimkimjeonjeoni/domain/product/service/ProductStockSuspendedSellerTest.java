package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

// 실제 MySQL 이 필요하다: docker compose up -d mysql redis 후 실행
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
class ProductStockSuspendedSellerTest {

	@Autowired
	private ProductStockService productStockService;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private SellerRepository sellerRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PlatformTransactionManager transactionManager;

	private TransactionTemplate transaction;
	private Long sellerId;
	private Long productId;

	@BeforeEach
	void setUp() {
		transaction = new TransactionTemplate(transactionManager);
		String unique = UUID.randomUUID().toString().substring(0, 12);
		sellerId = sellerRepository.save(Seller.create(unique, "password", unique + "@example.com", unique, "대표",
			"010-0000-0000", "주소")).getId();
		changeSellerStatus("APPROVED");
		Product product = Product.create(sellerId, 1L, 1L, "정지셀러테스트", 19000, "설명", 10, null);
		product.approve();
		productId = productRepository.save(product).getId();
	}

	@AfterEach
	void tearDown() {
		productRepository.deleteById(productId);
		sellerRepository.deleteById(sellerId);
	}

	@Test
	@DisplayName("정지된 셀러의 상품은 새로 주문할 수 없지만, 이미 주문한 재고는 복구된다")
	void suspendedSeller_restoresButCannotBeOrdered() {
		decrease(3);
		changeSellerStatus("SUSPENDED");

		assertThatThrownBy(() -> decrease(1))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);
		transaction.executeWithoutResult(status -> productStockService.restoreStockList(Map.of(productId, 3)));

		assertThat(findStock()).isEqualTo(10);
	}

	@Test
	@DisplayName("상품을 미리 조회한 뒤 셀러가 정지되면, 재고 부족이 아니라 상품 없음으로 응답한다")
	void sellerSuspendedAfterRead_throwsNotFound() {
		assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
			productRepository.findApprovedProduct(productId).orElseThrow();
			CompletableFuture.runAsync(() -> changeSellerStatus("SUSPENDED")).join();
			productStockService.decreaseStockList(Map.of(productId, 1));
		})).extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);
		assertThat(findStock()).isEqualTo(10);
	}

	private void decrease(int quantity) {
		transaction.executeWithoutResult(
			status -> productStockService.decreaseStockList(Map.of(productId, quantity)));
	}

	private void changeSellerStatus(String status) {
		jdbcTemplate.update("update sellers set status = ? where id = ?", status, sellerId);
	}

	private int findStock() {
		return jdbcTemplate.queryForObject("select stock from products where id = ?", Integer.class, productId);
	}
}
