package com.kimkimkimjeonjeoni.domain.claim.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ClaimErrorCode;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimCreateRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimItemRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimCreateResponse;
import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.entity.ClaimItem;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimReasonType;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;
import com.kimkimkimjeonjeoni.domain.claim.repository.ClaimItemRepository;
import com.kimkimkimjeonjeoni.domain.claim.repository.ClaimRepository;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.entity.ProductSnapshot;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderItemRepository;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderRepository;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;

/**
 * 클레임 생성 테스트
 */
@ExtendWith(MockitoExtension.class)
class ClaimServiceTest {

	private static final Long CUSTOMER_ID = 1L;
	private static final Long ORDER_ID = 100L;
	private static final Long ITEM_ID = 10L;
	private static final Long OTHER_BRAND_ITEM_ID = 11L;
	private static final Long BRAND_ID = 5L;
	private static final Long CLAIM_ID = 50L;

	@Mock
	private OrderRepository orderRepository;
	@Mock
	private OrderItemRepository orderItemRepository;
	@Mock
	private ClaimRepository claimRepository;
	@Mock
	private ClaimItemRepository claimItemRepository;
	@Captor
	private ArgumentCaptor<List<ClaimItem>> claimItemsCaptor;

	private ClaimService claimService;

	@BeforeEach
	void setUp() {
		claimService = new ClaimService(new OrderService(orderRepository, orderItemRepository), claimRepository,
			claimItemRepository);

		Order order = BeanUtils.instantiateClass(Order.class);
		ReflectionTestUtils.setField(order, "id", ORDER_ID);
		ReflectionTestUtils.setField(order, "status", OrderStatus.PAID);

		// 두 상품 모두 배송 준비 전, 수량 2개
		given(orderRepository.findByIdAndCustomerIdForUpdate(ORDER_ID, CUSTOMER_ID)).willReturn(Optional.of(order));
		given(orderItemRepository.findAllByOrderIdOrderByIdAsc(ORDER_ID))
			.willReturn(List.of(orderItem(ITEM_ID, BRAND_ID), orderItem(OTHER_BRAND_ITEM_ID, 6L)));
	}

	@Test
	@DisplayName("클레임과 클레임 상품을 저장한다")
	void createClaim_success_savesClaimAndItems() {
		given(claimRepository.save(any(Claim.class))).willAnswer(invocation -> {
			Claim claim = invocation.getArgument(0);
			ReflectionTestUtils.setField(claim, "id", CLAIM_ID);
			assertThat(claim.getBrandId()).isEqualTo(BRAND_ID);
			return claim;
		});

		ClaimCreateResponse response = claimService.createClaim(CUSTOMER_ID,
			request(ClaimType.CANCEL, item(ITEM_ID, 2)));

		assertThat(response.getClaimId()).isEqualTo(CLAIM_ID);
		assertThat(response.getClaimStatus()).isEqualTo(ClaimStatus.REQUESTED);
		verify(claimItemRepository).saveAll(claimItemsCaptor.capture());
		assertThat(claimItemsCaptor.getValue())
			.extracting(ClaimItem::getClaimId, ClaimItem::getOrderItemId, ClaimItem::getQuantity)
			.containsExactly(tuple(CLAIM_ID, ITEM_ID, 2));
	}

	@Test
	@DisplayName("이미 진행 중인 클레임이 있는 상품은 요청할 수 없다")
	void createClaim_activeClaim_throws() {
		given(claimItemRepository.findOrderItemIdListByClaimStatusIn(anyCollection(), anyCollection()))
			.willReturn(List.of(ITEM_ID));

		assertRejected(request(ClaimType.CANCEL, item(ITEM_ID, 1)), ClaimErrorCode.ACTIVE_CLAIM_EXISTS);
	}

	@Test
	@DisplayName("배송 완료 전 반품, 남은 수량 초과, 여러 브랜드 요청은 거절한다")
	void createClaim_invalidItems_throws() {
		assertRejected(request(ClaimType.RETURN, item(ITEM_ID, 1)), ClaimErrorCode.ORDER_ITEM_NOT_CLAIMABLE);
		assertRejected(request(ClaimType.CANCEL, item(ITEM_ID, 3)), ClaimErrorCode.CLAIM_QUANTITY_EXCEEDED);
		assertRejected(request(ClaimType.CANCEL, item(ITEM_ID, 1), item(OTHER_BRAND_ITEM_ID, 1)),
			ClaimErrorCode.MULTIPLE_BRANDS_NOT_ALLOWED);
	}

	private void assertRejected(ClaimCreateRequest request, ClaimErrorCode errorCode) {
		assertThatThrownBy(() -> claimService.createClaim(CUSTOMER_ID, request))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(errorCode);
		verify(claimRepository, never()).save(any());
	}

	private ClaimCreateRequest request(ClaimType claimType, ClaimItemRequest... items) {
		ClaimCreateRequest request = new ClaimCreateRequest();
		ReflectionTestUtils.setField(request, "orderId", ORDER_ID);
		ReflectionTestUtils.setField(request, "claimType", claimType);
		ReflectionTestUtils.setField(request, "claimReasonType", ClaimReasonType.CHANGE_OF_MIND);
		ReflectionTestUtils.setField(request, "pickupAddress", "서울시 강남구");
		ReflectionTestUtils.setField(request, "items", Arrays.asList(items));
		return request;
	}

	private ClaimItemRequest item(Long orderItemId, int quantity) {
		ClaimItemRequest item = new ClaimItemRequest();
		ReflectionTestUtils.setField(item, "orderItemId", orderItemId);
		ReflectionTestUtils.setField(item, "quantity", quantity);
		return item;
	}

	private OrderItem orderItem(Long id, Long brandId) {
		ProductSnapshot product = BeanUtils.instantiateClass(ProductSnapshot.class);
		ReflectionTestUtils.setField(product, "brandId", brandId);
		OrderItem orderItem = BeanUtils.instantiateClass(OrderItem.class);
		ReflectionTestUtils.setField(orderItem, "id", id);
		ReflectionTestUtils.setField(orderItem, "product", product);
		ReflectionTestUtils.setField(orderItem, "quantity", 2);
		ReflectionTestUtils.setField(orderItem, "status", OrderItemStatus.ORDERED);
		return orderItem;
	}
}
