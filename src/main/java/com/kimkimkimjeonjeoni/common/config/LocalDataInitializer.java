package com.kimkimkimjeonjeoni.common.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.enums.AdminRole;
import com.kimkimkimjeonjeoni.domain.admin.entity.Admin;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.entity.Grade;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;
import com.kimkimkimjeonjeoni.domain.customer.repository.GradeRepository;

import lombok.RequiredArgsConstructor;

// 로컬 개발용 테스트 계정
// 관리자 생성 및 회원가입 api 생성 후 super 관리자 뺴고 삭제 예정
@Component
@Profile("local")
@RequiredArgsConstructor
public class LocalDataInitializer implements ApplicationRunner {

	// 로컬 테스트 계정 공통 비밀번호
	private static final String TEST_PASSWORD = "test1234!";

	// 속성
	private final AdminRepository adminRepository;
	private final CustomerRepository customerRepository;
	private final GradeRepository gradeRepository;
	private final PasswordEncoder passwordEncoder;

	// 기능
	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		createAdmin("super", "최고관리자", AdminRole.SUPER);
		// TODO: 관리자 생성 API 구현 후 제거 (SUPER 계정으로 API를 통해 생성)
		createAdmin("operator", "운영관리자", AdminRole.OPERATOR);
		createAdmin("cs", "상담관리자", AdminRole.CS);
		// TODO: 회원가입 API 구현 후 제거
		createCustomer("customer", "테스트회원");
		createGrades();
	}

	// 등급 정책 (WELCOME, SILVER, GOLD)
	private void createGrades() {
		if (gradeRepository.count() > 0) {
			return;
		}
		gradeRepository.save(Grade.create(GradeName.WELCOME, 0L, "5% 쿠폰"));
		gradeRepository.save(Grade.create(GradeName.SILVER, 1_000_000L, "10% 쿠폰"));
		gradeRepository.save(Grade.create(GradeName.GOLD, 2_000_000L, "20% 쿠폰"));
	}

	private void createAdmin(String loginId, String name, AdminRole role) {
		if (adminRepository.findByLoginId(loginId).isPresent()) {
			return;
		}
		adminRepository.save(Admin.create(loginId, passwordEncoder.encode(TEST_PASSWORD), name,
			loginId + "@example.com", "010-0000-0000", role));
	}

	private void createCustomer(String loginId, String nickname) {
		if (customerRepository.findByLoginIdAndDeletedAtIsNull(loginId).isPresent()) {
			return;
		}
		customerRepository.save(Customer.create(loginId, passwordEncoder.encode(TEST_PASSWORD), nickname,
			loginId + "@example.com", "010-0000-0000", null));
	}
}
