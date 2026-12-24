package com.kimkimkimjeonjeoni.domain.coupon.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CouponEvent;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponIssueType;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CouponEventRepository;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CouponRepository;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CustomerCouponRepository;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
class CustomerCouponConcurrencyTest {

	private static final int TOTAL_QUANTITY = 100;
	private static final int THREAD_POOL_SIZE = 32;

	@Autowired
	private CustomerCouponService customerCouponService;

	@Autowired
	private CouponRepository couponRepository;

	@Autowired
	private CouponEventRepository couponEventRepository;

	@Autowired
	private CustomerCouponRepository customerCouponRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private Long couponId;

	@BeforeEach
	void setUp() {
		LocalDateTime now = LocalDateTime.now();
		Coupon coupon = couponRepository.save(Coupon.create(CouponIssueType.PLATFORM, null, 1L, "동시성 테스트 쿠폰",
			CouponDiscountType.AMOUNT, BigDecimal.valueOf(1000), null, null, TOTAL_QUANTITY, now.minusDays(1),
			now.plusDays(1), now.minusDays(1), now.plusDays(7), false));
		couponId = coupon.getId();
		couponEventRepository.save(CouponEvent.create(coupon, "동시성 테스트 이벤트", now.minusHours(1), 1L));
	}

	@AfterEach
	void tearDown() {
		if (couponId == null) {
			return;
		}
		// 이 테스트가 만든 쿠폰과 그 쿠폰의 이벤트, 발급 내역만 지운다
		jdbcTemplate.update("delete from customer_coupons where coupon_id = ?", couponId);
		jdbcTemplate.update("delete from coupon_events where coupon_id = ?", couponId);
		couponRepository.deleteById(couponId);
	}

	@Test
	@DisplayName("100장 쿠폰에 1,000명이 동시에 요청하면 정확히 100장만 발급된다")
	void issueCoupon_1000Customers_100Coupons() throws InterruptedException {
		int requestCount = 1000;
		AtomicInteger successCount = new AtomicInteger();
		Map<String, Integer> failCounts = new ConcurrentHashMap<>();

		runConcurrently(requestCount, index -> {
			customerCouponService.issueCoupon((long)index + 1, couponId);
			successCount.incrementAndGet();
		}, failCounts);

		Coupon coupon = couponRepository.findById(couponId).orElseThrow();
		System.out.printf("[결과] 성공 %d / 실패 %s / issuedQuantity %d / 발급 행 수 %d%n", successCount.get(),
			failCounts, coupon.getIssuedQuantity(), countIssuedRows());

		assertThat(countIssuedRows()).isEqualTo(TOTAL_QUANTITY);
		assertThat(coupon.getIssuedQuantity()).isEqualTo(TOTAL_QUANTITY);
		// 실패는 모두 수량 소진이어야 한다 (락 타임아웃·DB 에러 같은 다른 실패가 섞이면 안 된다)
		assertThat(failCounts).containsExactly(Map.entry(CouponErrorCode.COUPON_SOLD_OUT.getCode(), 900));
	}

	@Test
	@DisplayName("같은 회원이 동시에 10번 요청해도 1장만 발급된다")
	void issueCoupon_sameCustomer10Times_1Coupon() throws InterruptedException {
		Long customerId = 1L;
		Map<String, Integer> failCounts = new ConcurrentHashMap<>();

		runConcurrently(10, index -> customerCouponService.issueCoupon(customerId, couponId), failCounts);

		Coupon coupon = couponRepository.findById(couponId).orElseThrow();
		System.out.printf("[결과] 실패 %s / issuedQuantity %d / 발급 행 수 %d%n", failCounts,
			coupon.getIssuedQuantity(), countIssuedRows());

		assertThat(customerCouponRepository.existsByCustomerIdAndCouponId(customerId, couponId)).isTrue();
		assertThat(countIssuedRows()).isEqualTo(1);
		assertThat(coupon.getIssuedQuantity()).isEqualTo(1);
		// 나머지 9번은 UNIQUE 위반(DB 에러)이 아니라 중복 발급 에러로 막혀야 한다
		assertThat(failCounts).containsExactly(Map.entry(CouponErrorCode.COUPON_ALREADY_ISSUED.getCode(), 9));
	}

	// 로컬 DB에 다른 쿠폰 데이터가 있어도 영향받지 않도록 이 테스트 쿠폰의 발급 행만 센다
	private long countIssuedRows() {
		return jdbcTemplate.queryForObject("select count(*) from customer_coupons where coupon_id = ?", Long.class,
			couponId);
	}

	// requestCount개의 요청을 스레드 풀에서 동시에 실행하고, 모두 끝날 때까지 기다린다.
	// 실패한 요청은 에러 코드(BusinessException이 아니면 예외 클래스 이름)별로 센다.
	private void runConcurrently(int requestCount, IssueTask task, Map<String, Integer> failCounts)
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

		startLatch.countDown();
		doneLatch.await();
		executorService.shutdown();
	}

	@FunctionalInterface
	private interface IssueTask {
		void run(int index) throws Exception;
	}
}
