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

}
