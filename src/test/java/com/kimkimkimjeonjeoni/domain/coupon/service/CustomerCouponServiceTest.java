package com.kimkimkimjeonjeoni.domain.coupon.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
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

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
class CustomerCouponServiceTest {

	@Autowired
	private CustomerCouponService customerCouponService;

	@Autowired
	private CouponRepository couponRepository;

	@Autowired
	private CouponEventRepository couponEventRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private final List<Long> createdCouponIds = new ArrayList<>();

	@AfterEach
	void tearDown() {
		// 이 테스트가 만든 쿠폰과 그 쿠폰의 이벤트, 발급 내역만 지운다
		for (Long couponId : createdCouponIds) {
			jdbcTemplate.update("delete from customer_coupons where coupon_id = ?", couponId);
			jdbcTemplate.update("delete from coupon_events where coupon_id = ?", couponId);
			couponRepository.deleteById(couponId);
		}
	}

	@Test
	@DisplayName("이벤트 오픈 전에는 발급할 수 없다")
	void issueCoupon_beforeOpen() {
		LocalDateTime now = LocalDateTime.now();
		Long couponId = saveCouponWithEvent(10, now.minusDays(1), now.plusDays(1), now.plusHours(1));

		assertErrorCode(() -> customerCouponService.issueCoupon(1L, couponId),
			CouponErrorCode.COUPON_EVENT_NOT_OPENED);
	}

	@Test
	@DisplayName("발급 기간이 끝나면 발급할 수 없다")
	void issueCoupon_afterIssueEnd() {
		LocalDateTime now = LocalDateTime.now();
		Long couponId = saveCouponWithEvent(10, now.minusDays(2), now.minusDays(1), now.minusDays(2));

		assertErrorCode(() -> customerCouponService.issueCoupon(1L, couponId), CouponErrorCode.COUPON_ISSUE_ENDED);
	}

	@Test
	@DisplayName("수량이 모두 소진되면 발급할 수 없다")
	void issueCoupon_soldOut() {
		LocalDateTime now = LocalDateTime.now();
		Long couponId = saveCouponWithEvent(1, now.minusDays(1), now.plusDays(1), now.minusHours(1));
		customerCouponService.issueCoupon(1L, couponId);

		assertErrorCode(() -> customerCouponService.issueCoupon(2L, couponId), CouponErrorCode.COUPON_SOLD_OUT);
	}

	@Test
	@DisplayName("발급이 중지된 쿠폰은 발급할 수 없다")
	void issueCoupon_stopped() {
		LocalDateTime now = LocalDateTime.now();
		Long couponId = saveCouponWithEvent(10, now.minusDays(1), now.plusDays(1), now.minusHours(1));
		Coupon coupon = couponRepository.findById(couponId).orElseThrow();
		coupon.stop();
		couponRepository.save(coupon);

		assertErrorCode(() -> customerCouponService.issueCoupon(1L, couponId), CouponErrorCode.COUPON_STOPPED);
	}

	@Test
	@DisplayName("이미 발급받은 회원은 다시 발급받을 수 없다")
	void issueCoupon_alreadyIssued() {
		LocalDateTime now = LocalDateTime.now();
		Long couponId = saveCouponWithEvent(10, now.minusDays(1), now.plusDays(1), now.minusHours(1));
		customerCouponService.issueCoupon(1L, couponId);

		assertErrorCode(() -> customerCouponService.issueCoupon(1L, couponId),
			CouponErrorCode.COUPON_ALREADY_ISSUED);
	}

	@Test
	@DisplayName("셀러 쿠폰은 선착순 이벤트 없이 발급된다")
	void issueCoupon_sellerCouponWithoutEvent() {
		LocalDateTime now = LocalDateTime.now();
		Long couponId = saveCoupon(CouponIssueType.SELLER, 1L, null, now.minusDays(1), now.plusDays(1));

		customerCouponService.issueCoupon(1L, couponId);

		assertThat(couponRepository.findById(couponId).orElseThrow().getIssuedQuantity()).isEqualTo(1);
	}

	@Test
	@DisplayName("플랫폼 쿠폰은 선착순 이벤트가 없으면 발급할 수 없다")
	void issueCoupon_platformCouponWithoutEvent() {
		LocalDateTime now = LocalDateTime.now();
		Long couponId = saveCoupon(CouponIssueType.PLATFORM, null, 1L, now.minusDays(1), now.plusDays(1));

		assertErrorCode(() -> customerCouponService.issueCoupon(1L, couponId),
			CouponErrorCode.COUPON_EVENT_NOT_FOUND);
	}

	private Long saveCoupon(CouponIssueType issueType, Long brandId, Long adminId, LocalDateTime issueStartAt,
		LocalDateTime issueEndAt) {
		Coupon coupon = couponRepository.save(Coupon.create(issueType, brandId, adminId, "이벤트 없는 테스트 쿠폰",
			CouponDiscountType.AMOUNT, BigDecimal.valueOf(1000), null, null, 10, issueStartAt, issueEndAt,
			issueStartAt, issueEndAt.plusDays(7), false));
		createdCouponIds.add(coupon.getId());
		return coupon.getId();
	}

	private Long saveCouponWithEvent(int totalQuantity, LocalDateTime issueStartAt, LocalDateTime issueEndAt,
		LocalDateTime openAt) {
		Coupon coupon = couponRepository.save(Coupon.create(CouponIssueType.PLATFORM, null, 1L, "경계값 테스트 쿠폰",
			CouponDiscountType.AMOUNT, BigDecimal.valueOf(1000), null, null, totalQuantity, issueStartAt, issueEndAt,
			issueStartAt, issueEndAt.plusDays(7), false));
		createdCouponIds.add(coupon.getId());
		couponEventRepository.save(CouponEvent.create(coupon, "경계값 테스트 이벤트", openAt, 1L));
		return coupon.getId();
	}

	private void assertErrorCode(Runnable action, CouponErrorCode expected) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.satisfies(e -> assertThat(((BusinessException)e).getErrorCode()).isEqualTo(expected));
	}
}
