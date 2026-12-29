package com.kimkimkimjeonjeoni.domain.customer.dto.response;

import com.kimkimkimjeonjeoni.domain.customer.entity.Grade;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class GradeListGetResponse {

	private final Long gradeId;
	private final GradeName name;
	private final Long minAmount;
	private final String couponName;

	public static GradeListGetResponse from(Grade grade) {
		return new GradeListGetResponse(
			grade.getId(),
			grade.getName(),
			grade.getMinAmount(),
			grade.getCouponName());
	}
}
