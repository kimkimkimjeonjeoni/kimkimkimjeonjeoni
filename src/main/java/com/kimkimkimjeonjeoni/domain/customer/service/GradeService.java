package com.kimkimkimjeonjeoni.domain.customer.service;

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

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GradeService {

	private final GradeRepository gradeRepository;
	private final CustomerRepository customerRepository;

	public List<GradeListGetResponse> findGradeList() {

		List<Grade> grades = gradeRepository.findAllByOrderByMinAmountAsc();

		List<GradeListGetResponse> response = grades.stream()
			.map(grade -> GradeListGetResponse.from(grade))
			.toList();

		return response;
	}

	public CustomerGradeGetResponse findCustomerGrade(AuthUser authUser) {

		// 회원 조회 (탈퇴시 조회 x)
		Customer customer = customerRepository.findByIdAndDeletedAtIsNull(authUser.getId())
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));

		// 등급 정책 조회 (기준 금액 오름차순)
		List<Grade> grades = gradeRepository.findAllByOrderByMinAmountAsc();

		// 다음 등급 찾기, 골드면 null 값
		Grade nextGrade = null;

		for (Grade grade : grades) {

			// 내 등급보다 높은 등급인지
			boolean isHigherGrade = grade.getName().compareTo(customer.getGrade()) > 0;

			if (isHigherGrade) {
				nextGrade = grade;
				break;
			}
		}

		// 등급 정책 -> dto 변환
		List<GradeGetResponse> gradeResponses = grades.stream()
			.map(grade -> GradeGetResponse.from(grade))
			.toList();

		// dto 반환
		return CustomerGradeGetResponse.from(customer, nextGrade, gradeResponses);
	}
}
