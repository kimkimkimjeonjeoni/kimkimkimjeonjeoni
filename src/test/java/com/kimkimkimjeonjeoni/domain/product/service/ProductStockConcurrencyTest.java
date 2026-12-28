package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.GlobalExceptionHandler;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

// 실제 MySQL 이 필요하다: docker compose up -d mysql redis 후 실행
// 여러 트랜잭션이 필요해 롤백할 수 없으므로, 만든 상품은 테스트가 끝나면 직접 지운다
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
class ProductStockConcurrencyTest {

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

	private final ExecutorService executor = Executors.newFixedThreadPool(20);
	private TransactionTemplate transaction;
	private Long firstId;
	private Long secondId;

	@BeforeEach
	void setUp() {
		transaction = new TransactionTemplate(transactionManager);
		firstId = saveApprovedProduct();
		secondId = saveApprovedProduct();
	}

	@AfterEach
	void tearDown() {
		executor.shutdownNow();
		productRepository.deleteAllById(List.of(firstId, secondId));
	}

	@Test
	@DisplayName("재고 10개에 20명이 동시에 1개씩 주문하면 10명만 성공하고 재고는 0이 된다")
	void decreaseStockList_concurrentOrders_neverOversells() throws Exception {
		List<Throwable> failures = runConcurrently(20, index -> order(Map.of(firstId, 1)));

		assertThat(failures).hasSize(10).allSatisfy(failure -> assertThat(failure)
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_OUT_OF_STOCK));
		assertThat(findStock(firstId)).isZero();
	}

	@Test
	@DisplayName("같은 상품들을 서로 반대 순서로 담아 동시에 주문하고 취소해도 데드락 없이 모두 처리된다")
	void oppositeOrders_noDeadlock() throws Exception {
		List<Throwable> failures = runConcurrently(20, index -> {
			Map<Long, Integer> quantities = new LinkedHashMap<>();
			quantities.put(index % 2 == 0 ? firstId : secondId, 1);
			quantities.put(index % 2 == 0 ? secondId : firstId, 1);
			for (int count = 0; count < 3; count++) {
				transaction.executeWithoutResult(status -> productStockService.restoreStockList(quantities));
				order(quantities);
			}
		});

		assertThat(failures).isEmpty();
		assertThat(findStock(firstId)).isEqualTo(10);
		assertThat(findStock(secondId)).isEqualTo(10);
	}

	@Test
	@DisplayName("한 상품의 재고가 부족하면 먼저 차감한 상품의 재고도 되돌아간다")
	void decreaseStockList_partlyOutOfStock_rollsBackAll() {
		assertThatThrownBy(() -> order(Map.of(firstId, 1, secondId, 11)))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_OUT_OF_STOCK);

		assertThat(findStock(firstId)).isEqualTo(10);
		assertThat(findStock(secondId)).isEqualTo(10);
	}

	@Test
	@DisplayName("주문 트랜잭션에서 상품을 미리 조회했어도, 그 사이 바뀐 최신 재고에서 차감한다")
	void decreaseStockList_afterStaleRead_usesLatestStock() {
		transaction.executeWithoutResult(status -> {
			assertThat(productRepository.findById(firstId).orElseThrow().getStock()).isEqualTo(10);
			CompletableFuture.runAsync(() -> order(Map.of(firstId, 4)), executor).join();
			productStockService.decreaseStockList(Map.of(firstId, 1));
		});

		assertThat(findStock(firstId)).isEqualTo(5);
	}

	@Test
	@DisplayName("상품을 미리 조회한 뒤 상품이 삭제되면, 재고 부족이 아니라 상품 없음으로 응답한다")
	void decreaseStockList_deletedAfterRead_throwsNotFound() {
		assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
			productRepository.findById(firstId).orElseThrow();
			CompletableFuture.runAsync(() -> jdbcTemplate
				.update("update products set deleted_at = now() where id = ?", firstId), executor).join();
			productStockService.decreaseStockList(Map.of(firstId, 1));
		})).extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);
	}

	@Test
	@DisplayName("주문할 상품을 조회한 뒤 셀러가 정지되면, 재고를 차감하지 않고 상품 없음으로 응답한다")
	void decreaseStockList_sellerSuspendedAfterRead_throwsNotFound() {
		String unique = UUID.randomUUID().toString().substring(0, 12);
		Seller seller = Seller.create(unique, "password", unique + "@example.com", unique, "대표", "010-0000-0000",
			"주소");
		seller.approve(LocalDateTime.now());
		Long sellerId = sellerRepository.save(seller).getId();
		try {
			jdbcTemplate.update("update products set seller_id = ? where id = ?", sellerId, firstId);
			// 주문 생성과 같은 격리 수준
			transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);

			assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
				assertThat(productRepository.findApprovedProduct(firstId)).isPresent();
				CompletableFuture.runAsync(() -> jdbcTemplate
					.update("update sellers set status = 'SUSPENDED' where id = ?", sellerId), executor).join();
				productStockService.decreaseStockList(Map.of(firstId, 1));
			})).extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);

			assertThat(findStock(firstId)).isEqualTo(10);
		} finally {
			sellerRepository.deleteById(sellerId);
		}
	}

	@Test
	@DisplayName("취소 트랜잭션에서 상품을 미리 조회했어도, 그 사이 바뀐 최신 재고에 복구한다")
	void restoreStockList_afterStaleRead_usesLatestStock() {
		transaction.executeWithoutResult(status -> {
			assertThat(productRepository.findById(firstId).orElseThrow().getStock()).isEqualTo(10);
			CompletableFuture.runAsync(() -> order(Map.of(firstId, 4)), executor).join();
			productStockService.restoreStockList(Map.of(firstId, 1));
		});

		assertThat(findStock(firstId)).isEqualTo(7);
	}

	@Test
	@DisplayName("주문한 뒤 삭제된 상품은 새로 주문할 수 없지만 재고는 복구된다")
	void deletedProduct_restoresButCannotBeOrdered() {
		order(Map.of(firstId, 3));
		jdbcTemplate.update("update products set deleted_at = now() where id = ?", firstId);

		assertThatThrownBy(() -> order(Map.of(firstId, 1)))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);
		transaction.executeWithoutResult(status -> productStockService.restoreStockList(Map.of(firstId, 3)));

		assertThat(findStock(firstId)).isEqualTo(10);
	}

	@Test
	@DisplayName("승인되지 않은 상품은 주문할 수 없다")
	void decreaseStockList_notApproved_throws() {
		jdbcTemplate.update("update products set status = 'PENDING' where id = ?", firstId);

		assertThatThrownBy(() -> order(Map.of(firstId, 1)))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);
		assertThat(findStock(firstId)).isEqualTo(10);
	}

	@Test
	@DisplayName("주문 트랜잭션 밖에서 호출하면 예외를 던진다")
	void withoutTransaction_throws() {
		assertThatThrownBy(() -> productStockService.decreaseStockList(Map.of(firstId, 1)))
			.isInstanceOf(IllegalTransactionStateException.class);
	}

	@Test
	@DisplayName("다른 트랜잭션이 상품을 오래 잠그고 있으면 3초쯤 기다리다 멈추고 409로 응답한다")
	void lockWaitTimeout_returnsConflict() {
		Throwable failure = transaction.execute(status -> {
			productRepository.findByIdForUpdate(firstId).orElseThrow();
			CompletableFuture<Void> waiting = CompletableFuture.runAsync(() -> order(Map.of(firstId, 1)), executor);
			return catchThrowable(() -> waiting.orTimeout(10, TimeUnit.SECONDS).join()).getCause();
		});

		assertThat(failure).isInstanceOf(PessimisticLockingFailureException.class);
		assertThat(new GlobalExceptionHandler().handleLockFailure((PessimisticLockingFailureException)failure)
			.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
		assertThat(findStock(firstId)).isEqualTo(10);
	}

	private void order(Map<Long, Integer> quantities) {
		transaction.executeWithoutResult(status -> productStockService.decreaseStockList(quantities));
	}

	private List<Throwable> runConcurrently(int count, IntConsumer task) throws Exception {
		CountDownLatch start = new CountDownLatch(1);
		List<Future<Throwable>> futures = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			int index = i;
			futures.add(executor.submit(() -> {
				start.await();
				return catchThrowable(() -> task.accept(index));
			}));
		}
		start.countDown();

		List<Throwable> failures = new ArrayList<>();
		for (Future<Throwable> future : futures) {
			Throwable failure = future.get(Duration.ofSeconds(30).toMillis(), TimeUnit.MILLISECONDS);
			if (failure != null) {
				failures.add(failure);
			}
		}
		return failures;
	}

	private int findStock(Long productId) {
		return jdbcTemplate.queryForObject("select stock from products where id = ?", Integer.class, productId);
	}

	private Long saveApprovedProduct() {
		Product product = Product.create(9_000_001L, 1L, 1L, "재고차감테스트", 19000, "설명", 10, null);
		product.approve();
		return productRepository.save(product).getId();
	}
}
