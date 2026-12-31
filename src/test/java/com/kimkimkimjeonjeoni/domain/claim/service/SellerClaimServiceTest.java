package com.kimkimkimjeonjeoni.domain.claim.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.errorcode.ClaimErrorCode;
import com.kimkimkimjeonjeoni.domain.brand.service.BrandService;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.SellerClaimSearchRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.SellerClaimDetailResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.SellerClaimItemResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.SellerClaimListResponse;
import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.entity.ClaimItem;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimReasonType;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;
import com.kimkimkimjeonjeoni.domain.claim.repository.ClaimItemRepository;
import com.kimkimkimjeonjeoni.domain.claim.repository.ClaimRepository;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.entity.ProductSnapshot;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderItemRepository;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;

@ExtendWith(MockitoExtension.class)
class SellerClaimServiceTest {

	private static final Long SELLER_ID = 1L;
	private static final Long BRAND_ID = 2L;
	private static final Long ORDER_ID = 3L;

	@Mock
	private ClaimRepository claimRepository;
	@Mock
	private ClaimItemRepository claimItemRepository;
	@Mock
	private OrderItemRepository orderItemRepository;
	@Mock
	private BrandService brandService;
	@Mock
	private OrderService orderService;

	@InjectMocks
	private SellerClaimService sellerClaimService;

	@BeforeEach
	void setUp() {
		given(brandService.findBrandId(SELLER_ID)).willReturn(BRAND_ID);
	}

	@Test
	@DisplayName("목록: 클레임마다 자기 상품만 담고, 상품은 한 번에 조회한다")
	void findClaimList_groupsItemsByClaim() {
		List<Claim> claims = List.of(claim(10L), claim(11L));
		List<OrderItem> orderItems = List.of(orderItem(100L, "셔츠"), orderItem(101L, "바지"));
		given(claimRepository.findSellerClaimList(eq(BRAND_ID), any(), any(), any()))
			.willReturn(new PageImpl<>(claims));
		given(claimItemRepository.findAllByClaimIdInOrderByIdAsc(List.of(10L, 11L))).willReturn(
			List.of(ClaimItem.create(10L, 100L, 1, 10_000L), ClaimItem.create(11L, 101L, 2, 20_000L)));
		given(orderItemRepository.findAllById(List.of(100L, 101L))).willReturn(orderItems);

		List<SellerClaimListResponse> content = sellerClaimService.findClaimList(SELLER_ID,
			new SellerClaimSearchRequest(null, null, null, null)).getContent();

		assertThat(content).extracting(SellerClaimListResponse::getClaimId).containsExactly(10L, 11L);
		assertThat(content.get(0).getItems()).extracting(SellerClaimItemResponse::getProductName)
			.containsExactly("셔츠");
		assertThat(content.get(1).getItems()).extracting(SellerClaimItemResponse::getProductName)
			.containsExactly("바지");
		then(orderItemRepository).should(times(1)).findAllById(any());
	}

	@Test
	@DisplayName("상세: 주문번호, 클레임을 요청한 수량, 반품 배송비를 뺀 환불 금액을 보여 준다")
	void findClaim_returnsDetail() {
		Claim claim = Claim.create(ORDER_ID, 4L, BRAND_ID, ClaimType.RETURN, ClaimReasonType.CHANGE_OF_MIND, null,
			"서울시", 20_000L, "key", "hash");
		OrderItem orderItem = orderItem(100L, "셔츠");
		Order order = mock(Order.class);
		given(order.getOrderNumber()).willReturn("ORDER-1");
		given(claimRepository.findByIdAndBrandId(10L, BRAND_ID)).willReturn(Optional.of(claim));
		given(orderService.findOrder(ORDER_ID)).willReturn(order);
		given(claimItemRepository.findAllByClaimIdInOrderByIdAsc(List.of(10L))).willReturn(
			List.of(ClaimItem.create(10L, 100L, 2, 20_000L)));
		given(orderItemRepository.findAllById(List.of(100L))).willReturn(List.of(orderItem));

		SellerClaimDetailResponse response = sellerClaimService.findClaim(SELLER_ID, 10L);

		assertThat(response.getOrderNumber()).isEqualTo("ORDER-1");
		assertThat(response.getPickupAddress()).isEqualTo("서울시");
		assertThat(response.getRefundAmount()).isEqualTo(17_000L);
		assertThat(response.getShippingFee()).isEqualTo(3_000L);
		assertThat(response.getItems()).extracting(SellerClaimItemResponse::getQuantity).containsExactly(2);
	}

	@Test
	@DisplayName("상세: 없는 클레임이거나 다른 브랜드의 클레임이면 404")
	void findClaim_notFound_throws() {
		given(claimRepository.findByIdAndBrandId(10L, BRAND_ID)).willReturn(Optional.empty());

		assertThatThrownBy(() -> sellerClaimService.findClaim(SELLER_ID, 10L))
			.extracting("errorCode").isEqualTo(ClaimErrorCode.CLAIM_NOT_FOUND);
		then(orderService).shouldHaveNoInteractions();
	}

	private Claim claim(Long id) {
		Claim claim = Claim.create(ORDER_ID, 4L, BRAND_ID, ClaimType.RETURN, ClaimReasonType.DEFECT, null, "서울시",
			20_000L, "key", "hash");
		ReflectionTestUtils.setField(claim, "id", id);
		return claim;
	}

	private OrderItem orderItem(Long id, String productName) {
		OrderItem orderItem = mock(OrderItem.class);
		given(orderItem.getId()).willReturn(id);
		given(orderItem.getProduct()).willReturn(
			ProductSnapshot.from(new ProductOrderInfo(id, BRAND_ID, "브랜드", productName, 10_000, 10, null)));
		return orderItem;
	}
}
