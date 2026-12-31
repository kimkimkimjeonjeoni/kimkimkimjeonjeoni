package com.kimkimkimjeonjeoni.domain.claim.component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ClaimErrorCode;
import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.entity.ClaimItem;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;
import com.kimkimkimjeonjeoni.domain.coupon.service.OrderCouponService;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.payment.service.RefundService;
import com.kimkimkimjeonjeoni.domain.product.service.ProductStockService;
import com.kimkimkimjeonjeoni.domain.timesale.service.TimeSaleStockService;

import lombok.RequiredArgsConstructor;

/** 취소, 반품 클레임의 환불 완료 처리
 * - 취소는 요청 즉시 처리
 * - 반품은 셀러 검수 완료 후
 */
@Component
@RequiredArgsConstructor
public class ClaimRefundProcessor {

	private final RefundService refundService;
	private final OrderService orderService;
	private final ProductStockService productStockService;
	private final TimeSaleStockService timeSaleStockService;
	private final OrderCouponService orderCouponService;

	@Transactional(propagation = Propagation.MANDATORY)
	public void refund(Order order, Claim claim, List<ClaimItem> claimItems, LocalDateTime now) {

		// 1. 교환은 환불 없음
		if (claim.getClaimType() == ClaimType.EXCHANGE) {
			throw new BusinessException(ClaimErrorCode.INVALID_CLAIM);
		}

		// 2. 클레임 완료 (완료할 수 없는 상태면 여기서 예외 -> 환불하지 않음)
		claim.complete(now);

		// 3. 주문 상품: 환불 수량 · 금액 반영, 남은 수량이 없으면 취소 / 반품 완료
		List<OrderItem> allOrderItems = orderService.findOrderItemList(order.getId());
		Map<Long, OrderItem> orderItems = allOrderItems.stream()
			.collect(Collectors.toMap(OrderItem::getId, Function.identity()));
		for (ClaimItem claimItem : claimItems) {
			OrderItem orderItem = orderItems.get(claimItem.getOrderItemId());
			orderItem.refund(claimItem.getQuantity(), claimItem.getRefundAmount());
			if (orderItem.isFullyRefunded()) {
				if (claim.getClaimType() == ClaimType.CANCEL) {
					orderItem.markCancelled();
				} else {
					orderItem.markReturned();
				}
			}
		}

		// 4. 재고/타임세일 한정 수량: 환불한 수량만큼 되돌린다 (타임세일이 끝났어도 되돌림)
		productStockService.restoreStockList(sumQuantities(claimItems, orderItems,
			orderItem -> orderItem.getProduct().getProductId()));
		timeSaleStockService.restoreList(sumQuantities(claimItems, orderItems, OrderItem::getTimeSaleProductId));

		// 5. 쿠폰: 주문 전체가 환불되면 주문의 쿠폰 전부, 아니면 이번에 전부 환불된 상품의 셀러 쿠폰만
		boolean wholeOrderRefunded = allOrderItems.stream().allMatch(OrderItem::isFullyRefunded);
		if (wholeOrderRefunded) {
			orderCouponService.restoreCouponList(order.getCustomerId(), order.getId());
		} else {
			orderCouponService.restoreCouponListByIds(order.getCustomerId(),
				findFullyRefundedSellerCouponIds(claimItems, orderItems));
		}

		// 6. 주문: 모든 상품이 끝났으면 전부 환불이면 주문 취소, 확정된 상품이 있으면 주문 완료
		if (allOrderItems.stream().allMatch(item -> item.getStatus().isFinished())) {
			if (wholeOrderRefunded) {
				order.markCancelled();
			} else {
				order.markCompleted();
			}
		}

		// 7. PortOne 부분 취소 + 결제/환불 기록 (환불한 뒤 롤백되지 않도록 마지막에 처리, 실패하면 예외 -> 모두 롤백)
		refundService.refund(order.getId(), claim.getId(), claim.getRefundAmount(), refundReason(claim), now);
	}

	// ============================== Helper ===================================

	// 다시 시도해도 같은 요청이 되도록 클레임 번호는 넣지 않는다 (롤백되면 번호가 바뀜)
	private String refundReason(Claim claim) {
		return claim.getClaimType() == ClaimType.CANCEL ? "주문 취소 환불" : "반품 환불";
	}

	// 클레임 수량을 key 별로
	private Map<Long, Integer> sumQuantities(List<ClaimItem> claimItems, Map<Long, OrderItem> orderItems,
		Function<OrderItem, Long> key) {
		return claimItems.stream()
			.filter(claimItem -> key.apply(orderItems.get(claimItem.getOrderItemId())) != null)
			.collect(Collectors.toMap(claimItem -> key.apply(orderItems.get(claimItem.getOrderItemId())),
				ClaimItem::getQuantity, Integer::sum));
	}

	// 전부 환불된 상품의 셀러 쿠폰
	private List<Long> findFullyRefundedSellerCouponIds(List<ClaimItem> claimItems, Map<Long, OrderItem> orderItems) {
		return claimItems.stream()
			.map(claimItem -> orderItems.get(claimItem.getOrderItemId()))
			.filter(orderItem -> orderItem.isFullyRefunded() && orderItem.getSellerCustomerCouponId() != null)
			.map(OrderItem::getSellerCustomerCouponId)
			.toList();
	}
}
