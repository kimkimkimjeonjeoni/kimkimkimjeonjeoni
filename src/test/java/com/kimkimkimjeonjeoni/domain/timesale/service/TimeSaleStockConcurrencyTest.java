package com.kimkimkimjeonjeoni.domain.timesale.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.TimeSaleErrorCode;
import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSale;
import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSaleProduct;
import com.kimkimkimjeonjeoni.domain.timesale.repository.TimeSaleProductRepository;
import com.kimkimkimjeonjeoni.domain.timesale.repository.TimeSaleRepository;

@SpringBootTest
class TimeSaleStockConcurrencyTest {

	private static final int THREAD_POOL_SIZE = 32;

	@Autowired
	private TimeSaleStockService timeSaleStockService;

	@Autowired
	private TimeSaleRepository timeSaleRepository;

	@Autowired
	private TimeSaleProductRepository timeSaleProductRepository;

	@Autowired
	private TransactionTemplate transactionTemplate;

	private Long timeSaleId;

	@BeforeEach
	void setUp() {
		LocalDateTime now = LocalDateTime.now();
		timeSaleId = timeSaleRepository.save(TimeSale.create("동시성 테스트 타임세일", now.minusHours(1), now.plusHours(1),
			1L)).getId();
	}

	@AfterEach
	void tearDown() {
		// 이 테스트가 만든 타임세일과 그 상품만 지운다
		timeSaleProductRepository.deleteAll(
			timeSaleProductRepository.findAllByTimeSaleIdIn(List.of(timeSaleId)));
		timeSaleRepository.deleteById(timeSaleId);
	}

	@Test
	@DisplayName("한정 수량 100개에 1,000건이 동시에 주문하면 정확히 100개만 팔린다")
	void deduct_1000Orders_100Limit() throws InterruptedException {
		Long id = saveTimeSaleProduct(1L, 100);
		AtomicInteger successCount = new AtomicInteger();
		Map<String, Integer> failCounts = new ConcurrentHashMap<>();

		runConcurrently(1000, index -> {
			deductInTransaction(Map.of(id, 1));
			successCount.incrementAndGet();
		}, failCounts);

		int soldQuantity = findSoldQuantity(id);
		System.out.printf("[결과] 성공 %d / 실패 %s / soldQuantity %d%n", successCount.get(), failCounts, soldQuantity);

		assertThat(successCount.get()).isEqualTo(100);
		assertThat(soldQuantity).isEqualTo(100);
		// 실패는 모두 수량 소진이어야 한다 (락 타임아웃, 데드락 같은 다른 실패가 섞이면 안 된다)
		assertThat(failCounts).containsExactly(Map.entry(TimeSaleErrorCode.TIME_SALE_SOLD_OUT.getCode(), 900));
	}

	@Test
	@DisplayName("두 상품을 서로 반대 순서로 담은 주문이 동시에 와도 데드락 없이 모두 처리된다")
	void deduct_reverseOrder_noDeadlock() throws InterruptedException {
		Long first = saveTimeSaleProduct(1L, 1000);
		Long second = saveTimeSaleProduct(2L, 1000);
		AtomicInteger successCount = new AtomicInteger();
		Map<String, Integer> failCounts = new ConcurrentHashMap<>();

		runConcurrently(200, index -> {
			// 짝수 번째 주문은 first -> second, 홀수 번째 주문은 second -> first 순서로 담는다
			Map<Long, Integer> quantities = new LinkedHashMap<>();
			if (index % 2 == 0) {
				quantities.put(first, 1);
				quantities.put(second, 1);
			} else {
				quantities.put(second, 1);
				quantities.put(first, 1);
			}
			deductInTransaction(quantities);
			successCount.incrementAndGet();
		}, failCounts);

		System.out.printf("[결과] 성공 %d / 실패 %s / soldQuantity %d, %d%n", successCount.get(), failCounts,
			findSoldQuantity(first), findSoldQuantity(second));

		assertThat(failCounts).isEmpty();
		assertThat(findSoldQuantity(first)).isEqualTo(200);
		assertThat(findSoldQuantity(second)).isEqualTo(200);
	}

	private Long saveTimeSaleProduct(Long productId, int limitQuantity) {
		TimeSale timeSale = timeSaleRepository.findById(timeSaleId).orElseThrow();
		return timeSaleProductRepository.save(TimeSaleProduct.create(timeSale, productId, limitQuantity, 1000))
			.getId();
	}

	private int findSoldQuantity(Long id) {
		return timeSaleProductRepository.findById(id).orElseThrow().getSoldQuantity();
	}

	// 실제 주문처럼 하나의 트랜잭션 안에서 차감한다 (락은 트랜잭션이 끝날 때 풀린다)
	private void deductInTransaction(Map<Long, Integer> quantities) {
		transactionTemplate.executeWithoutResult(status -> timeSaleStockService.deductList(quantities));
	}

	// requestCount개의 요청을 스레드 풀에서 동시에 실행하고, 모두 끝날 때까지 기다린다.
	// 실패한 요청은 에러 코드(BusinessException이 아니면 예외 클래스 이름)별로 센다.
	private void runConcurrently(int requestCount, OrderTask task, Map<String, Integer> failCounts)
		throws InterruptedException {
		ExecutorService executorService = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
		CountDownLatch startLatch = new CountDownLatch(1);
		CountDownLatch doneLatch = new CountDownLatch(requestCount);

		for (int i = 0; i < requestCount; i++) {
			int index = i;
			executorService.submit(() -> {
				try {
					startLatch.await();
					task.run(index);
				} catch (BusinessException e) {
					failCounts.merge(e.getErrorCode().getCode(), 1, Integer::sum);
				} catch (Exception e) {
					failCounts.merge(e.getClass().getSimpleName(), 1, Integer::sum);
				} finally {
					doneLatch.countDown();
				}
			});
		}

		try {
			startLatch.countDown();
			assertThat(doneLatch.await(60, TimeUnit.SECONDS)).as("60초 안에 모든 요청이 끝나야 한다").isTrue();
		} finally {
			// 시간 초과, 인터럽트로 끝나도 남은 작업을 멈추고 스레드가 정리될 때까지 기다린다
			executorService.shutdownNow();
			executorService.awaitTermination(10, TimeUnit.SECONDS);
		}
	}

	@FunctionalInterface
	private interface OrderTask {
		void run(int index);
	}
}
