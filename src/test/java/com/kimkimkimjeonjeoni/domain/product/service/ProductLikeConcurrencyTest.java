package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

// 실제 MySQL 이 필요하다: docker compose up -d mysql redis 후 실행
// 개발 DB 의 다른 데이터를 지우지 않도록 테이블은 다시 만들지 않고(update), 이 테스트가 만든 데이터만 지운다
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
class ProductLikeConcurrencyTest {

	private static final int THREAD_COUNT = 32;

	@Autowired
	private ProductLikeService productLikeService;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PlatformTransactionManager transactionManager;

	private Long productId;

	@BeforeEach
	void setUp() {
		Product product = Product.create(1L, 1L, 1L, "동시성 테스트 상품", 10000, "설명", 10, null);
		product.approve();
		productId = productRepository.save(product).getId();
	}

	@AfterEach
	void tearDown() {
		jdbcTemplate.update("delete from product_likes where product_id = ?", productId);
		productRepository.deleteById(productId);
	}

	@Test
	@DisplayName("고객 100명이 동시에 좋아요하면 좋아요 수가 정확히 100이 된다")
	void likeProduct_manyCustomersAtOnce_countsEveryLike() throws InterruptedException {
		int requestCount = 100;

		AtomicInteger successCount = runConcurrently(requestCount,
			index -> productLikeService.likeProduct(1_000_000L + index, productId));

		assertThat(successCount.get()).isEqualTo(requestCount);
		assertThat(productRepository.findLikeCountById(productId)).isEqualTo(requestCount);
		assertThat(countLikeRows()).isEqualTo(requestCount);
	}

	@Test
	@DisplayName("같은 고객이 동시에 좋아요를 여러 번 보내도 1번만 성공하고 나머지는 409가 된다")
	void likeProduct_sameCustomerAtOnce_onlyOneSucceeds() throws InterruptedException {
		int requestCount = 30;
		AtomicInteger conflictCount = new AtomicInteger();

		AtomicInteger successCount = runConcurrently(requestCount, index -> {
			try {
				productLikeService.likeProduct(1_000_000L, productId);
			} catch (BusinessException exception) {
				if (exception.getErrorCode() == ProductErrorCode.PRODUCT_LIKE_ALREADY_EXISTS) {
					conflictCount.incrementAndGet();
				}
				throw exception;
			}
		});

		assertThat(successCount.get()).isEqualTo(1);
		assertThat(conflictCount.get()).isEqualTo(requestCount - 1);
		assertThat(productRepository.findLikeCountById(productId)).isEqualTo(1);
		assertThat(countLikeRows()).isEqualTo(1);
	}

	@Test
	@DisplayName("같은 고객이 동시에 좋아요 취소를 여러 번 보내도 1번만 줄어들어 음수가 되지 않는다")
	void unlikeProduct_sameCustomerAtOnce_decreasesOnlyOnce() throws InterruptedException {
		productLikeService.likeProduct(1_000_000L, productId);
		int requestCount = 30;
		AtomicInteger notFoundCount = new AtomicInteger();

		AtomicInteger successCount = runConcurrently(requestCount, index -> {
			try {
				productLikeService.unlikeProduct(1_000_000L, productId);
			} catch (BusinessException exception) {
				if (exception.getErrorCode() == ProductErrorCode.PRODUCT_LIKE_NOT_FOUND) {
					notFoundCount.incrementAndGet();
				}
				throw exception;
			}
		});

		assertThat(successCount.get()).isEqualTo(1);
		// 나머지가 DB 오류가 아니라 모두 "좋아요하지 않은 상품"으로 실패했는지 확인한다
		assertThat(notFoundCount.get()).isEqualTo(requestCount - 1);
		assertThat(productRepository.findLikeCountById(productId)).isZero();
		assertThat(countLikeRows()).isZero();
	}

	@ParameterizedTest(name = "{0}")
	@ValueSource(strings = {"deleted_at = now()", "status = 'PENDING'"})
	@DisplayName("좋아요를 처리하는 사이 상품이 삭제되거나 승인이 풀리면 404를 던지고 좋아요를 남기지 않는다")
	void likeProduct_productBecomesUnavailable_rollsBack(String change) {
		CompletableFuture<?> like = new TransactionTemplate(transactionManager).execute(status -> {
			// 셀러의 변경이 아직 커밋되지 않아서, 좋아요 요청은 승인된 상품으로 보고 확인을 통과한다
			jdbcTemplate.update("update products set " + change + " where id = ?", productId);
			CompletableFuture<?> future = CompletableFuture
				.supplyAsync(() -> productLikeService.likeProduct(1_000_000L, productId));
			// 좋아요 수를 늘리는 UPDATE 는 셀러의 변경이 끝날 때까지 기다린다
			assertThatThrownBy(() -> future.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);
			return future;
		});

		assertThatThrownBy(() -> like.get(10, TimeUnit.SECONDS)).cause()
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);
		assertThat(productRepository.findLikeCountById(productId)).isZero();
		assertThat(countLikeRows()).isZero();
	}

	// 모든 스레드를 출발선에 세워 두고 한꺼번에 출발시켜 요청이 최대한 겹치게 한다
	private AtomicInteger runConcurrently(int requestCount, IndexedTask task) throws InterruptedException {
		ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
		CountDownLatch start = new CountDownLatch(1);
		CountDownLatch done = new CountDownLatch(requestCount);
		AtomicInteger successCount = new AtomicInteger();

		for (int i = 0; i < requestCount; i++) {
			int index = i;
			executor.submit(() -> {
				try {
					start.await();
					task.run(index);
					successCount.incrementAndGet();
				} catch (Exception ignored) {
					// 실패한 요청은 성공 수에 넣지 않는다
				} finally {
					done.countDown();
				}
			});
		}
		start.countDown();
		boolean finished = done.await(30, TimeUnit.SECONDS);
		executor.shutdown();
		assertThat(finished).isTrue();
		return successCount;
	}

	private int countLikeRows() {
		return jdbcTemplate.queryForObject("select count(*) from product_likes where product_id = ?",
			Integer.class, productId);
	}

	@FunctionalInterface
	private interface IndexedTask {
		void run(int index);
	}
}
