package com.kimkimkimjeonjeoni.domain.customer.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.customer.dto.response.GradeListGetResponse;
import com.kimkimkimjeonjeoni.domain.customer.entity.Grade;
import com.kimkimkimjeonjeoni.domain.customer.repository.GradeRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GradeService {

	private final GradeRepository gradeRepository;

	public List<GradeListGetResponse> findGradeList() {

		List<Grade> grades = gradeRepository.findAllByOrderByMinAmountAsc();

		List<GradeListGetResponse> response = grades.stream()
			.map(grade -> GradeListGetResponse.from(grade))
			.toList();

		return response;
	}
}
