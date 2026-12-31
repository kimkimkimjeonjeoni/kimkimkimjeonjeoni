package com.kimkimkimjeonjeoni.domain.customer.service;

import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimkimkimjeonjeoni.domain.customer.entity.Grade;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;
import com.kimkimkimjeonjeoni.domain.customer.repository.GradeRepository;

@ExtendWith(MockitoExtension.class)
public class GradeServiceTest {
	@Mock
	private GradeRepository gradeRepository;
	@Mock
	private CustomerRepository customerRepository;

	@InjectMocks
	private GradeService gradeService;

	@Test
	@DisplayName("등급별 금액 구간으로 갱신한다")
	void updateCustomerGrades() {
		// given: 등급 정책 3개가 있다
		given(gradeRepository.findAllByOrderByMinAmountAsc()).willReturn(List.of(
			Grade.create(GradeName.WELCOME, 0L, "5% 쿠폰"),
			Grade.create(GradeName.SILVER, 1_000_000L, "10% 쿠폰"),
			Grade.create(GradeName.GOLD, 2_000_000L, "20% 쿠폰")));

		// when: 배치 로직을 실행한다.
		gradeService.updateCustomerGrades();

		// then: 세 구간으로 update를 부른다.
		verify(customerRepository).updateGrade(
			eq(GradeName.WELCOME), eq(0L), eq(1_000_000L), any(LocalDateTime.class));

		verify(customerRepository).updateGrade(
			eq(GradeName.SILVER), eq(1_000_000L), eq(2_000_000L), any(LocalDateTime.class));

		verify(customerRepository).updateGrade(
			eq(GradeName.GOLD), eq(2_000_000L), eq(Long.MAX_VALUE), any(LocalDateTime.class));
	}

	@Test
	@DisplayName("등급이 없으면 갱신하지 않는다")
	void updateCustomerGradesWithoutPolicy() {

		// given
		given(gradeRepository.findAllByOrderByMinAmountAsc()).willReturn(List.of());

		// when
		gradeService.updateCustomerGrades();

		// then
		verifyNoInteractions(customerRepository);
	}

}
