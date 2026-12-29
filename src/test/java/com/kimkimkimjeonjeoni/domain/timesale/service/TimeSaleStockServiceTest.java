package com.kimkimkimjeonjeoni.domain.timesale.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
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
	private TimeSaleService timeSaleService;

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
	@DisplayName("주문이 타임세일 상품을 조회한 뒤 다른 주문이 먼저 차감해도 최신 판매 수량에서 차감한다")
	void deduct_afterStaleRead_usesLatestSoldQuantity() {
		LocalDateTime now = LocalDateTime.now();
		Long id = saveTimeSaleProduct(now.minusHours(1), now.plusHours(1), 10);
		Long productId = timeSaleProductRepository.findById(id).orElseThrow().getProductId();

		inTransaction(() -> {
			assertThat(timeSaleService.findInProgressTimeSaleMap(List.of(productId), now)).containsKey(productId);
			// 다른 스레드 = 다른 주문의 트랜잭션
			CompletableFuture.runAsync(() -> inTransaction(() -> timeSaleStockService.deductList(Map.of(id, 3))))
				.join();
			timeSaleStockService.deductList(Map.of(id, 1));
		});

		assertThat(findSoldQuantity(id)).isEqualTo(4);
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
