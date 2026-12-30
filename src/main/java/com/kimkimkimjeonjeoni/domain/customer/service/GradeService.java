package com.kimkimkimjeonjeoni.domain.customer.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CustomerErrorCode;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerGradeGetResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.GradeGetResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.GradeListGetResponse;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.entity.Grade;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;
import com.kimkimkimjeonjeoni.domain.customer.repository.GradeRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GradeService {

	private final GradeRepository gradeRepository;
	private final CustomerRepository customerRepository;

	// 등급 정책 목록 조회
	public List<GradeListGetResponse> findGradeList() {

		List<Grade> grades = gradeRepository.findAllByOrderByMinAmountAsc();

		List<GradeListGetResponse> response = grades.stream()
			.map(grade -> GradeListGetResponse.from(grade))
			.toList();

		return response;
	}

	// 내 등급, 구매 실적, 이번 달 등급 쿠폰
	public CustomerGradeGetResponse findCustomerGrade(AuthUser authUser) {

		// 1. 회원 조회 (탈퇴시 조회 x)
		Customer customer = customerRepository.findByIdAndDeletedAtIsNull(authUser.getId())
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));

		// 2. 등급 정책 조회 (기준 금액 오름차순)
		List<Grade> grades = gradeRepository.findAllByOrderByMinAmountAsc();

		// 3. 다음 등급 찾기, 골드면 null 값
		Grade nextGrade = null;

		for (Grade grade : grades) {

			// 내 등급보다 높은 등급인지
			boolean isHigherGrade = grade.getName().compareTo(customer.getGrade()) > 0;

			if (isHigherGrade) {
				nextGrade = grade;
				break;
			}
		}

		// 4. 등급 정책 -> dto 변환
		List<GradeGetResponse> gradeResponses = grades.stream()
			.map(grade -> GradeGetResponse.from(grade))
			.toList();

		// 5. dto 반환
		return CustomerGradeGetResponse.from(customer, nextGrade, gradeResponses);
	}

	// 매월 1일 등급 자동 업데이트
	@Transactional
	public void updateCustomerGrades() {

		// 등급을 최소 금액부터 오름차순으로 정렬
		List<Grade> grades = gradeRepository.findAllByOrderByMinAmountAsc();
		if (grades.isEmpty()) {
			log.error("[등급갱신] 실패: grades 테이블에 등급 정책이 없습니다");
			return;
		}

		LocalDateTime now = LocalDateTime.now();
		// 각 등급 별로 반복문 실행
		for (int i = 0; i < grades.size(); i++) {

			// welcome(0) -> silver(1) -> gold(2)
			Grade grade = grades.get(i);

			// 다음 등급이 있으면 그 기준 금액을, 없으면 아주 큰 수를 nextMin에 대입
			long nextMin = i + 1 < grades.size() ? grades.get(i + 1).getMinAmount() : Long.MAX_VALUE;

			// 탈퇴한 회원, 해당 등급인 회원 제외 -> 등급 재배치 실행
			int count = customerRepository.updateGrade(grade.getName(), grade.getMinAmount(), nextMin, now);
			log.info("[등급갱신] grade={}, updatedCount={}", grade.getName(), count);
		}
	}
}
