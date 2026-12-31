package com.kimkimkimjeonjeoni.domain.customer.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.YearMonth;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.entity.Grade;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;
import com.kimkimkimjeonjeoni.domain.customer.repository.GradeRepository;

// 연결된 DB의 모든 회원에게 지급하므로 반드시 롤백한다
@Transactional
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
class GradeCouponServiceTest {

	@Autowired
	private GradeCouponService gradeCouponService;

	@Autowired
	private GradeRepository gradeRepository;

	@Autowired
	private CustomerRepository customerRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	@DisplayName("등급에 맞는 쿠폰을 한 번만 지급하고 탈퇴 회원은 제외한다")
	void issueMonthlyCoupons() {
		gradeRepository.deleteAllInBatch();
		gradeRepository.save(Grade.create(GradeName.WELCOME, 0L, "5% 쿠폰"));
		gradeRepository.save(Grade.create(GradeName.SILVER, 1_000_000L, "10% 쿠폰"));
		gradeRepository.save(Grade.create(GradeName.GOLD, 2_000_000L, "20% 쿠폰"));
		Long welcome = saveCustomer();
		Long silver = saveCustomer();
		Long gold = saveCustomer();
		Long suspended = saveCustomer();
		Long withdrawn = saveCustomer();
		jdbcTemplate.update("update customers set grade = 'SILVER' where id = ?", silver);
		jdbcTemplate.update("update customers set grade = 'GOLD' where id = ?", gold);
		jdbcTemplate.update("update customers set status = 'SUSPENDED' where id = ?", suspended);
		jdbcTemplate.update("update customers set deleted_at = now() where id = ?", withdrawn);

		gradeCouponService.issueMonthlyCoupons();
		gradeCouponService.issueMonthlyCoupons();

		assertIssued(welcome, 5);
		assertIssued(silver, 10);
		assertIssued(gold, 20);
		assertThat(countCoupons(suspended)).isZero();
		assertThat(countCoupons(withdrawn)).isZero();
		// 월말 23:59:59.999999까지 유효해야 한다 (다음 달로 반올림되면 안 된다)
		assertThat(jdbcTemplate.queryForObject(
			"select date_format(expires_at, '%Y-%m-%d %H:%i:%s.%f') from customer_coupons where customer_id = ?",
			String.class, welcome)).isEqualTo(YearMonth.now().atEndOfMonth() + " 23:59:59.999999");
	}

	private void assertIssued(Long customerId, int rate) {
		assertThat(countCoupons(customerId)).isEqualTo(1);
		Map<String, Object> coupon = jdbcTemplate.queryForMap("""
			select c.id, c.discount_value, c.issued_quantity, c.total_quantity from customer_coupons cc
			join coupons c on c.id = cc.coupon_id where cc.customer_id = ?""", customerId);
		int rows = jdbcTemplate.queryForObject("select count(*) from customer_coupons where coupon_id = ?",
			Integer.class, coupon.get("id"));
		assertThat(((Number)coupon.get("discount_value")).intValue()).isEqualTo(rate);
		assertThat(coupon.get("issued_quantity")).isEqualTo(rows);
		assertThat(coupon.get("total_quantity")).isEqualTo(rows);
	}

	private int countCoupons(Long customerId) {
		return jdbcTemplate.queryForObject("select count(*) from customer_coupons where customer_id = ?",
			Integer.class, customerId);
	}

	private Long saveCustomer() {
		String id = UUID.randomUUID().toString().substring(0, 8);
		return customerRepository.saveAndFlush(Customer.create("gc" + id, "password", "n" + id,
			id + "@test.com", "010-0000-0000", null)).getId();
	}
}
