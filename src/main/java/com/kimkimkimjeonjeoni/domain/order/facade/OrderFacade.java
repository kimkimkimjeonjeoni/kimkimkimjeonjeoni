package com.kimkimkimjeonjeoni.domain.order.facade;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.customer.dto.info.CustomerOrderInfo;
import com.kimkimkimjeonjeoni.domain.customer.service.CustomerService;
import com.kimkimkimjeonjeoni.domain.order.component.OrderCouponResolver;
import com.kimkimkimjeonjeoni.domain.order.component.OrderCoupons;
import com.kimkimkimjeonjeoni.domain.order.component.OrderTarget;
import com.kimkimkimjeonjeoni.domain.order.component.OrderTargetLoader;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderCalculation;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderCalculator;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderPreviewRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderPreviewResponse;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderFacade {

	private final CustomerService customerService;
	private final OrderTargetLoader orderTargetLoader;
	private final OrderCouponResolver orderCouponResolver;
	private final OrderCalculator orderCalculator;

	// 기능 : 주문서 미리보기 (계산만 하고 아무것도 저장하지 않음)
	public OrderPreviewResponse findOrderPreview(Long customerId, OrderPreviewRequest request) {
		// 1. 회원 조회
		CustomerOrderInfo customer = customerService.findCustomerOrderInfo(customerId);

		// 2. 주문 대상 (전체 주문이면 주문할 수 없는 상품 제외)
		OrderTarget target = orderTargetLoader.loadForPreview(customerId, request.getCartItemIds());

		// 3. 쿠폰 검증
		OrderCoupons coupons = orderCouponResolver.resolveForPreview(customerId, target,
			request.getSellerCoupons(), request.getPlatformCouponId());

		// 4. 금액 계산
		OrderCalculation calculation = orderCalculator.calculate(target, coupons);

		return OrderPreviewResponse.of(calculation, customer, target.getExcludedCartItemIds());
	}
}
