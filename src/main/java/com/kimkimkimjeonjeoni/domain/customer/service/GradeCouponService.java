package com.kimkimkimjeonjeoni.domain.customer.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponIssueType;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CouponRepository;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CustomerCouponRepository;
import com.kimkimkimjeonjeoni.domain.customer.entity.Grade;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;
import com.kimkimkimjeonjeoni.domain.customer.repository.GradeRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GradeCouponService {

	private static final BigDecimal MAX_DISCOUNT_AMOUNT = null;

	private final GradeRepository gradeRepository;
	private final CouponRepository couponRepository;
	private final CustomerCouponRepository customerCouponRepository;

	// 이번 달에 이미 지급한 등급은 건너뛴다
	@Transactional
	public void issueMonthlyCoupons() {
		LocalDateTime now = LocalDateTime.now();
		YearMonth month = YearMonth.from(now);
		LocalDateTime startAt = month.atDay(1).atStartOfDay();
		// LocalTime.MAX는 DB에서 반올림돼 다음 달 1일이 되므로 마이크로초까지만 쓴다
		LocalDateTime endAt = month.atEndOfMonth().atTime(LocalTime.of(23, 59, 59, 999_999_000));

		for (Grade grade : gradeRepository.findAllForUpdate()) {
			if (isIssued(grade, month)) {
				continue;
			}
			Coupon coupon = couponRepository.save(Coupon.create(CouponIssueType.PLATFORM, null, null,
				month.getMonthValue() + "월 " + grade.getName() + " " + grade.getCouponName(),
				CouponDiscountType.RATE, discountRate(grade.getName()), MAX_DISCOUNT_AMOUNT, null, 0,
				startAt, endAt, startAt, endAt, false));
			int count = customerCouponRepository.issueToGrade(coupon.getId(), grade.getName().name(), now, endAt);
			couponRepository.updateIssuedAll(coupon.getId(), count);
			grade.assignCoupon(coupon.getId());
			log.info("[등급쿠폰] grade={}, couponId={}, issuedCount={}", grade.getName(), coupon.getId(), count);
		}
	}

	private boolean isIssued(Grade grade, YearMonth month) {
		if (grade.getCouponPolicyId() == null) {
			return false;
		}
		return couponRepository.findById(grade.getCouponPolicyId())
			.map(coupon -> YearMonth.from(coupon.getValidStartAt()).equals(month))
			.orElse(false);
	}

	private BigDecimal discountRate(GradeName name) {
		return BigDecimal.valueOf(switch (name) {
			case WELCOME -> 5;
			case SILVER -> 10;
			case GOLD -> 20;
		});
	}
}
