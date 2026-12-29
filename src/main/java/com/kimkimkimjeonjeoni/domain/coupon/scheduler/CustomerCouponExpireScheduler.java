package com.kimkimkimjeonjeoni.domain.coupon.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.domain.coupon.service.CustomerCouponService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class CustomerCouponExpireScheduler {

	private final CustomerCouponService customerCouponService;

	// 10분마다 유효기간이 지난 미사용 쿠폰을 EXPIRED로 바꾼다
	// 같은 조건의 UPDATE 한 번이라 서버가 여러 대라 동시에 돌아도 결과가 같다
	@Scheduled(cron = "0 */10 * * * *")
	public void expireCoupons() {
		int expiredCount = customerCouponService.expireCoupons();
		if (expiredCount > 0) {
			log.info("만료 처리한 쿠폰 수: {}", expiredCount);
		}
	}
}
