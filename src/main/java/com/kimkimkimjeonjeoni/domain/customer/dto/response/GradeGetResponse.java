package com.kimkimkimjeonjeoni.domain.customer.dto.response;

import com.kimkimkimjeonjeoni.domain.customer.entity.Grade;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class GradeGetResponse {

	private final Long gradeId;

	private final GradeName name;

	private final Long minAmount;

	private final String couponName;

	public static GradeGetResponse from(Grade grade) {
		return new GradeGetResponse(
			grade.getId(),
			grade.getName(),
			grade.getMinAmount(),
			grade.getCouponName());
	}

}
