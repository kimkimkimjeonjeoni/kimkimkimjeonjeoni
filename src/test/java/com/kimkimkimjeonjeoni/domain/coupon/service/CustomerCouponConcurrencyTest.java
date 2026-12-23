package com.kimkimkimjeonjeoni.domain.coupon.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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

import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CouponEvent;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponIssueType;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CouponEventRepository;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CouponRepository;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CustomerCouponRepository;

@SpringBootTest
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

	private Long couponId;

	@BeforeEach
	void setUp() {
		LocalDateTime now = LocalDateTime.now();
		Coupon coupon = couponRepository.save(Coupon.create(CouponIssueType.PLATFORM, null, 1L, "동시성 테스트 쿠폰",
			CouponDiscountType.AMOUNT, BigDecimal.valueOf(1000), null, null, TOTAL_QUANTITY, now.minusDays(1),
			now.plusDays(1), now.minusDays(1), now.plusDays(7), false));
		couponEventRepository.save(CouponEvent.create(coupon, "동시성 테스트 이벤트", now.minusHours(1), 1L));
		couponId = coupon.getId();
	}

	@AfterEach
	void tearDown() {
		customerCouponRepository.deleteAllInBatch();
		couponEventRepository.deleteAllInBatch();
		couponRepository.deleteAllInBatch();
	}

	@Test
	@DisplayName("100장 쿠폰에 1,000명이 동시에 요청하면 정확히 100장만 발급된다")
	void issueCoupon_1000Customers_100Coupons() throws InterruptedException {
		int requestCount = 1000;
		AtomicInteger successCount = new AtomicInteger();
		AtomicInteger failCount = new AtomicInteger();

		runConcurrently(requestCount, index -> {
			customerCouponService.issueCoupon((long)index + 1, couponId);
			successCount.incrementAndGet();
		}, failCount);

		Coupon coupon = couponRepository.findById(couponId).orElseThrow();
		System.out.printf("[결과] 성공 %d / 실패 %d / issuedQuantity %d / 발급 행 수 %d%n", successCount.get(),
			failCount.get(), coupon.getIssuedQuantity(), customerCouponRepository.count());

		assertThat(customerCouponRepository.count()).isEqualTo(TOTAL_QUANTITY);
		assertThat(coupon.getIssuedQuantity()).isEqualTo(TOTAL_QUANTITY);
	}

	@Test
	@DisplayName("같은 회원이 동시에 10번 요청해도 1장만 발급된다")
	void issueCoupon_sameCustomer10Times_1Coupon() throws InterruptedException {
		Long customerId = 1L;
		AtomicInteger failCount = new AtomicInteger();

		runConcurrently(10, index -> customerCouponService.issueCoupon(customerId, couponId), failCount);

		Coupon coupon = couponRepository.findById(couponId).orElseThrow();
		System.out.printf("[결과] 실패 %d / issuedQuantity %d / 발급 행 수 %d%n", failCount.get(),
			coupon.getIssuedQuantity(), customerCouponRepository.count());

		assertThat(customerCouponRepository.existsByCustomerIdAndCouponId(customerId, couponId)).isTrue();
		assertThat(customerCouponRepository.count()).isEqualTo(1);
		assertThat(coupon.getIssuedQuantity()).isEqualTo(1);
	}

	// requestCount개의 요청을 스레드 풀에서 동시에 실행하고, 모두 끝날 때까지 기다린다.
	private void runConcurrently(int requestCount, IssueTask task, AtomicInteger failCount)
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
				} catch (Exception e) {
					failCount.incrementAndGet();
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
