package com.kimkimkimjeonjeoni.domain.timesale.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.TimeSaleErrorCode;
import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSale;
import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSaleProduct;
import com.kimkimkimjeonjeoni.domain.timesale.repository.TimeSaleProductRepository;
import com.kimkimkimjeonjeoni.domain.timesale.repository.TimeSaleRepository;

@SpringBootTest
class TimeSaleStockServiceTest {

	@Autowired
	private TimeSaleStockService timeSaleStockService;

	@Autowired
	private TimeSaleRepository timeSaleRepository;

	@Autowired
	private TimeSaleProductRepository timeSaleProductRepository;

	@Autowired
	private TransactionTemplate transactionTemplate;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PlatformTransactionManager transactionManager;

	private final List<Long> createdTimeSaleIds = new ArrayList<>();
	private final List<Long> createdTimeSaleProductIds = new ArrayList<>();

	@AfterEach
	void tearDown() {
		// 이 테스트가 만든 타임세일과 타임세일 상품만 지운다
		timeSaleProductRepository.deleteAllById(createdTimeSaleProductIds);
		timeSaleRepository.deleteAllById(createdTimeSaleIds);
	}

	@Test
	@DisplayName("진행 중인 타임세일 상품은 한정 수량만큼 차감되고, 복구하면 되돌아간다")
	void deductAndRestore() {
		LocalDateTime now = LocalDateTime.now();
		Long id = saveTimeSaleProduct(now.minusHours(1), now.plusHours(1), 10);

		inTransaction(() -> timeSaleStockService.deductList(Map.of(id, 3)));
		assertThat(findSoldQuantity(id)).isEqualTo(3);

		inTransaction(() -> timeSaleStockService.restoreList(Map.of(id, 2)));
		assertThat(findSoldQuantity(id)).isEqualTo(1);
	}

	@Test
	@DisplayName("남은 수량보다 많이 차감하면 실패하고 판매 수량은 그대로다")
	void deduct_soldOut() {
		LocalDateTime now = LocalDateTime.now();
		Long id = saveTimeSaleProduct(now.minusHours(1), now.plusHours(1), 2);

		assertErrorCode(() -> inTransaction(() -> timeSaleStockService.deductList(Map.of(id, 3))),
			TimeSaleErrorCode.TIME_SALE_SOLD_OUT);
		assertThat(findSoldQuantity(id)).isZero();
	}

	@Test
	@DisplayName("진행 중이 아닌 타임세일 상품은 차감할 수 없다")
	void deduct_notInProgress() {
		LocalDateTime now = LocalDateTime.now();
		Long id = saveTimeSaleProduct(now.plusHours(1), now.plusHours(2), 10);

		assertErrorCode(() -> inTransaction(() -> timeSaleStockService.deductList(Map.of(id, 1))),
			TimeSaleErrorCode.TIME_SALE_NOT_IN_PROGRESS);
	}

	@Test
	@DisplayName("여러 상품 중 하나라도 실패하면 앞에서 차감한 상품도 롤백된다")
	void deduct_rollbackAll() {
		LocalDateTime now = LocalDateTime.now();
		Long first = saveTimeSaleProduct(now.minusHours(1), now.plusHours(1), 10);
		Long second = saveTimeSaleProduct(now.minusHours(1), now.plusHours(1), 1);

		assertErrorCode(() -> inTransaction(() -> timeSaleStockService.deductList(Map.of(first, 1, second, 2))),
			TimeSaleErrorCode.TIME_SALE_SOLD_OUT);
		assertThat(findSoldQuantity(first)).isZero();
	}

	@Test
	@DisplayName("타임세일이 끝난 뒤에도 판매 수량은 복구된다")
	void restore_afterEnd() {
		LocalDateTime now = LocalDateTime.now();
		Long id = saveTimeSaleProduct(now.minusHours(1), now.plusHours(1), 10);
		inTransaction(() -> timeSaleStockService.deductList(Map.of(id, 2)));
		// 주문 후 결제 전에 타임세일이 끝난 상황: 종료 시각을 시작 시각으로 당긴다
		jdbcTemplate.update("update time_sales set end_at = start_at where id = ?", createdTimeSaleIds.get(0));

		inTransaction(() -> timeSaleStockService.restoreList(Map.of(id, 2)));
		assertThat(findSoldQuantity(id)).isZero();
	}

	@Test
	@DisplayName("판매 수량보다 많이 복구할 수 없다")
	void restore_overSold() {
		LocalDateTime now = LocalDateTime.now();
		Long id = saveTimeSaleProduct(now.minusHours(1), now.plusHours(1), 10);

		assertErrorCode(() -> inTransaction(() -> timeSaleStockService.restoreList(Map.of(id, 1))),
			TimeSaleErrorCode.INVALID_RESTORE_QUANTITY);
	}

	@Test
	@DisplayName("없는 타임세일 상품이면 404 에러를 던진다")
	void deduct_notFound() {
		assertErrorCode(() -> inTransaction(() -> timeSaleStockService.deductList(Map.of(Long.MAX_VALUE, 1))),
			TimeSaleErrorCode.TIME_SALE_PRODUCT_NOT_FOUND);
	}

	@Test
	@DisplayName("주문 트랜잭션 밖에서 부르면 락이 바로 풀리므로 호출 자체를 막는다")
	void deduct_withoutTransaction() {
		assertThatThrownBy(() -> timeSaleStockService.deductList(Map.of(1L, 1)))
			.isInstanceOf(IllegalTransactionStateException.class);
	}

	@Test
	@DisplayName("주문 트랜잭션이 먼저 조회해 둔 상품도 차감할 때는 DB의 최신 판매 수량으로 검사한다")
	void deduct_preloadedEntity_usesLatestSoldQuantity() {
		LocalDateTime now = LocalDateTime.now();
		Long id = saveTimeSaleProduct(now.minusHours(1), now.plusHours(1), 1);
		TransactionTemplate otherOrder = new TransactionTemplate(transactionManager);
		otherOrder.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

		assertErrorCode(() -> inTransaction(() -> {
			// 판매 수량 0일 때 상품을 먼저 조회해 둔다
			timeSaleProductRepository.findById(id).orElseThrow();
			// 그사이 다른 주문이 마지막 1개를 사서 커밋한다
			otherOrder.executeWithoutResult(status -> timeSaleStockService.deductList(Map.of(id, 1)));
			timeSaleStockService.deductList(Map.of(id, 1));
		}), TimeSaleErrorCode.TIME_SALE_SOLD_OUT);
		assertThat(findSoldQuantity(id)).isEqualTo(1);
	}

	@Test
	@DisplayName("락을 기다리는 동안 타임세일이 끝나면 차감할 수 없다")
	void deduct_endedWhileWaitingLock() throws Exception {
		LocalDateTime now = LocalDateTime.now();
		LocalDateTime endAt = now.plusSeconds(1);
		Long id = saveTimeSaleProduct(now.minusHours(1), endAt, 10);
		CountDownLatch locked = new CountDownLatch(1);

		// 앞 주문이 락을 잡은 채로 종료 시각이 지날 때까지 트랜잭션을 끝내지 않는다 (락 대기 한도 3초 안)
		CompletableFuture<Void> firstOrder = CompletableFuture.runAsync(() -> inTransaction(() -> {
			timeSaleStockService.deductList(Map.of(id, 1));
			locked.countDown();
			sleep(2000);
		}));
		// 앞 주문이 실패해 락을 못 잡으면 무한히 기다리지 않고 그 예외로 실패시킨다
		if (!locked.await(5, TimeUnit.SECONDS)) {
			firstOrder.get(5, TimeUnit.SECONDS);
		}
		// 뒤 주문이 종료 전에 출발해야 "락 대기 중 종료"를 검증할 수 있다
		assertThat(LocalDateTime.now()).isBefore(endAt);

		// 종료 전에 들어왔지만 락을 얻었을 때는 이미 끝난 상태다
		assertErrorCode(() -> inTransaction(() -> timeSaleStockService.deductList(Map.of(id, 1))),
			TimeSaleErrorCode.TIME_SALE_NOT_IN_PROGRESS);
		firstOrder.get();
		assertThat(findSoldQuantity(id)).isEqualTo(1);
	}

	@Test
	@DisplayName("같은 주문 트랜잭션에서 여러 번 차감, 복구해도 앞의 변경이 사라지지 않는다")
	void deductAndRestore_sameTransaction_keepsPreviousChanges() {
		LocalDateTime now = LocalDateTime.now();
		Long id = saveTimeSaleProduct(now.minusHours(1), now.plusHours(1), 10);

		inTransaction(() -> {
			timeSaleStockService.deductList(Map.of(id, 1));
			timeSaleStockService.deductList(Map.of(id, 2));
			timeSaleStockService.restoreList(Map.of(id, 1));
		});
		assertThat(findSoldQuantity(id)).isEqualTo(2);
	}

	private void sleep(long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private Long saveTimeSaleProduct(LocalDateTime startAt, LocalDateTime endAt, int limitQuantity) {
		TimeSale timeSale = timeSaleRepository.save(TimeSale.create("차감 테스트 타임세일", startAt, endAt, 1L));
		createdTimeSaleIds.add(timeSale.getId());
		TimeSaleProduct timeSaleProduct = timeSaleProductRepository
			.save(TimeSaleProduct.create(timeSale, 1L, limitQuantity, 1000));
		createdTimeSaleProductIds.add(timeSaleProduct.getId());
		return timeSaleProduct.getId();
	}

	private int findSoldQuantity(Long id) {
		return timeSaleProductRepository.findById(id).orElseThrow().getSoldQuantity();
	}

	// 실제 주문처럼 하나의 트랜잭션 안에서 부른다
	private void inTransaction(Runnable action) {
		transactionTemplate.executeWithoutResult(status -> action.run());
	}

	private void assertErrorCode(Runnable action, TimeSaleErrorCode expected) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.satisfies(e -> assertThat(((BusinessException)e).getErrorCode()).isEqualTo(expected));
	}
}
