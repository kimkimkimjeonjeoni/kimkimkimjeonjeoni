package com.kimkimkimjeonjeoni.domain.seller.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerRejectRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerSuspendRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerRejectResponse;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
class AdminSellerConcurrencyTest {

	private static final int REQUEST_COUNT = 10;

	@Autowired
	private AdminSellerService adminSellerService;

	@Autowired
	private SellerRepository sellerRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private Long sellerId;

	@AfterEach
	void tearDown() {
		if (sellerId != null) {
			sellerRepository.deleteById(sellerId);
		}
	}

	private Long saveSeller(SellerStatus status) {
		// 아이디·이메일·사업자번호는 UNIQUE라서, 로컬 DB에 남은 데이터와 겹치지 않도록 실행할 때마다 다른 값을 쓴다
		String suffix = String.valueOf(System.nanoTime() % 1_000_000_000L);
		Seller seller = sellerRepository.save(Seller.create("conc" + suffix, "encoded", "conc" + suffix + "@test.com",
			"conc-" + suffix, "동시성", "010-0000-0000", "서울"));
		if (status != SellerStatus.PENDING) {
			jdbcTemplate.update("update sellers set status = ? where id = ?", status.name(), seller.getId());
		}
		return seller.getId();
	}

	@Test
	@DisplayName("승인 5건과 반려 5건이 동시에 들어오면 하나만 반영되고 나머지는 SELLER-002로 실패한다")
	void approveAndReject_concurrently_onlyOneApplied() throws InterruptedException {
		sellerId = saveSeller(SellerStatus.PENDING);
		AtomicInteger successCount = new AtomicInteger();
		Map<String, AtomicInteger> errorCounts = new ConcurrentHashMap<>();
		Map<Integer, SellerStatus> successStatuses = new ConcurrentHashMap<>();
		Map<Integer, String> successReasons = new ConcurrentHashMap<>();

		runConcurrently(index -> {
			if (index % 2 == 0) {
				successStatuses.put(index, adminSellerService.approveSeller(sellerId).getStatus());
			} else {
				SellerRejectRequest request = new SellerRejectRequest();
				ReflectionTestUtils.setField(request, "reason", "반려 " + index);
				SellerRejectResponse response = adminSellerService.rejectSeller(sellerId, request);
				successStatuses.put(index, response.getStatus());
				successReasons.put(index, response.getRejectReason());
			}
		}, successCount, errorCounts);

		assertThat(successCount.get()).isEqualTo(1);
		assertThat(errorCounts.get("SELLER-002").get()).isEqualTo(REQUEST_COUNT - 1);

		// 성공 응답 1건의 결과가 DB 최종 상태와 같아야 한다
		Map<String, Object> saved = jdbcTemplate.queryForMap(
			"select status, approved_at, reject_reason from sellers where id = ?", sellerId);
		SellerStatus successStatus = successStatuses.values().iterator().next();
		assertThat(saved.get("status")).isEqualTo(successStatus.name());
		if (successStatus == SellerStatus.APPROVED) {
			assertThat(saved.get("approved_at")).isNotNull();
			assertThat(saved.get("reject_reason")).isNull();
		} else {
			assertThat(saved.get("approved_at")).isNull();
			assertThat(saved.get("reject_reason")).isEqualTo(successReasons.values().iterator().next());
		}
	}

	@Test
	@DisplayName("같은 셀러에 정지 10건이 동시에 들어오면 하나만 반영되고 나머지는 SELLER-007로 실패한다")
	void suspend_concurrently_onlyOneApplied() throws InterruptedException {
		sellerId = saveSeller(SellerStatus.APPROVED);
		AtomicInteger successCount = new AtomicInteger();
		Map<String, AtomicInteger> errorCounts = new ConcurrentHashMap<>();
		Map<Integer, String> reasons = new ConcurrentHashMap<>();

		runConcurrently(index -> {
			SellerSuspendRequest request = new SellerSuspendRequest();
			ReflectionTestUtils.setField(request, "reason", "정지 " + index);
			String saved = adminSellerService.suspendSeller(sellerId, request).getSuspendReason();
			reasons.put(index, saved);
		}, successCount, errorCounts);

		assertThat(successCount.get()).isEqualTo(1);
		assertThat(errorCounts.get("SELLER-007").get()).isEqualTo(REQUEST_COUNT - 1);

		// 성공 응답 1건의 정지 사유가 DB에 저장된 사유와 같아야 한다
		Map<String, Object> saved = jdbcTemplate.queryForMap(
			"select status, suspend_reason from sellers where id = ?", sellerId);
		assertThat(saved.get("status")).isEqualTo(SellerStatus.SUSPENDED.name());
		assertThat(saved.get("suspend_reason")).isEqualTo(reasons.values().iterator().next());
	}

	private void runConcurrently(IndexedTask task, AtomicInteger successCount, Map<String, AtomicInteger> errorCounts)
		throws InterruptedException {
		ExecutorService executor = Executors.newFixedThreadPool(REQUEST_COUNT);
		CountDownLatch ready = new CountDownLatch(REQUEST_COUNT);
		CountDownLatch start = new CountDownLatch(1);
		CountDownLatch done = new CountDownLatch(REQUEST_COUNT);
		for (int i = 0; i < REQUEST_COUNT; i++) {
			int index = i;
			executor.submit(() -> {
				ready.countDown();
				try {
					start.await();
					task.run(index);
					successCount.incrementAndGet();
				} catch (BusinessException e) {
					errorCounts.computeIfAbsent(e.getErrorCode().getCode(), key -> new AtomicInteger())
						.incrementAndGet();
				} catch (Exception e) {
					errorCounts.computeIfAbsent(e.getClass().getSimpleName(), key -> new AtomicInteger())
						.incrementAndGet();
				} finally {
					done.countDown();
				}
			});
		}
		ready.await();
		start.countDown();
		done.await();
		executor.shutdown();
	}

	@FunctionalInterface
	private interface IndexedTask {
		void run(int index) throws Exception;
	}
}
