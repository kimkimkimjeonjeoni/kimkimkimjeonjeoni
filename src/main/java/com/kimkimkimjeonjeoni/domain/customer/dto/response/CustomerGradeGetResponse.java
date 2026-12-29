package com.kimkimkimjeonjeoni.domain.customer.dto.response;

import java.util.List;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.entity.Grade;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class CustomerGradeGetResponse {

	private final GradeName grade;

	private final Long totalPurchaseAmount;

	private final GradeName nextGrade; // 골드면 null

	private final Long amountToNextGrade; // 골드면 null, 이미 기준을 넘겼으면 0

	private final List<GradeGetResponse> grades;

	public static CustomerGradeGetResponse from(Customer customer, Grade nextGrade, List<GradeGetResponse> grades) {

		// 골드면 다음 등급이 없으므로 둘 다 null
		GradeName nextGradeName = null;
		Long amountToNextGrade = null;

		// 다음 등급이 있으면 이름과 남은 금액을 채운다
		if (nextGrade != null) {
			nextGradeName = nextGrade.getName();

			// 남은 금액 = 다음 등급 기준 금액 - 내 구매 실적
			amountToNextGrade = nextGrade.getMinAmount() - customer.getTotalPurchaseAmount();

			// 이미 기준을 넘겼으면 0
			if (amountToNextGrade < 0) {
				amountToNextGrade = 0L;
			}
		}

		return new CustomerGradeGetResponse(
			customer.getGrade(),
			customer.getTotalPurchaseAmount(),
			nextGradeName,
			amountToNextGrade,
			grades);
	}
}
