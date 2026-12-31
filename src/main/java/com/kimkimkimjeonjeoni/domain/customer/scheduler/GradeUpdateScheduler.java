package com.kimkimkimjeonjeoni.domain.customer.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.domain.customer.service.GradeCouponService;
import com.kimkimkimjeonjeoni.domain.customer.service.GradeService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class GradeUpdateScheduler {

	// 속성
	private final GradeService gradeService;
	private final GradeCouponService gradeCouponService;

	// 생성자

	// 기능
	// cron = "초 분 시 일 월 요일"
	@Scheduled(cron = "0 0 5 1 * *", zone = "Asia/Seoul")
	public void updateGrades() {
		gradeService.updateCustomerGrades();
		gradeCouponService.issueMonthlyCoupons();
	}

	// 1일 지급이 실패했거나 서버가 꺼져 있던 달을 채운다 (이미 지급한 등급은 건너뜀)
	@Scheduled(cron = "0 30 5 * * *", zone = "Asia/Seoul")
	public void retryGradeCoupons() {
		gradeCouponService.issueMonthlyCoupons();
	}

}
