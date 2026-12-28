package com.kimkimkimjeonjeoni.domain.review.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.entity.ProductSnapshot;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderItemRepository;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderRepository;
import com.kimkimkimjeonjeoni.domain.review.dto.request.CreateReviewRequest;
import com.kimkimkimjeonjeoni.domain.review.dto.request.UpdateReviewRequest;
import com.kimkimkimjeonjeoni.domain.review.dto.response.ReviewResponse;
import com.kimkimkimjeonjeoni.domain.review.entity.Review;
import com.kimkimkimjeonjeoni.domain.review.exception.ReviewErrorCode;
import com.kimkimkimjeonjeoni.domain.review.repository.ReviewRepository;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

	@Mock
	private ReviewRepository reviewRepository;

	@Mock
	private OrderItemRepository orderItemRepository;

	@Mock
	private OrderRepository orderRepository;

	@InjectMocks
	private ReviewService reviewService;

	@Test
	@DisplayName("리뷰 작성 성공")
	void createReview_success() {
		// given
		Long memberId = 1L;
		CreateReviewRequest request = new CreateReviewRequest(1001L, 5, "만족합니다.");
		OrderItem orderItem = givenOrderItem(memberId);
		ProductSnapshot product = mock(ProductSnapshot.class);
		given(product.getProductId()).willReturn(2001L);
		given(orderItem.getProduct()).willReturn(product);
		given(orderItem.getStatus()).willReturn(OrderItemStatus.CONFIRMED);
		given(reviewRepository.existsByOrderItemId(1001L)).willReturn(false);
		given(reviewRepository.save(any(Review.class))).willAnswer(invocation -> {
			Review review = invocation.getArgument(0);
			ReflectionTestUtils.setField(review, "id", 10L);
			return review;
		});

		// when
		ReviewResponse response = reviewService.createReview(memberId, request);

		// then
		assertThat(response.getId()).isEqualTo(10L);
		assertThat(response.getProductId()).isEqualTo(2001L);
		assertThat(response.getRating()).isEqualTo(5);
		assertThat(response.getContent()).isEqualTo("만족합니다.");
		verify(reviewRepository).save(any(Review.class));
	}

	@Test
	@DisplayName("중복 주문상품 리뷰 작성 시 DUPLICATE_REVIEW 예외")
	void createReview_duplicateOrderItem_throwsException() {
		// given
		CreateReviewRequest request = new CreateReviewRequest(1001L, 5, "중복 리뷰");
		OrderItem orderItem = givenOrderItem(1L);
		given(orderItem.getStatus()).willReturn(OrderItemStatus.CONFIRMED);
		given(reviewRepository.existsByOrderItemId(1001L)).willReturn(true);

		// when & then
		assertThatThrownBy(() -> reviewService.createReview(1L, request))
			.isInstanceOf(BusinessException.class)
			.extracting(ex -> ((BusinessException)ex).getErrorCode())
			.isEqualTo(ReviewErrorCode.DUPLICATE_REVIEW);

		verify(reviewRepository, never()).save(any());
	}

	@Test
	@DisplayName("구매 확정 전 주문상품 리뷰 작성 시 REVIEW_NOT_ALLOWED 예외")
	void createReview_notConfirmed_throwsException() {
		// given
		CreateReviewRequest request = new CreateReviewRequest(1001L, 5, "확정 전");
		OrderItem orderItem = givenOrderItem(1L);
		given(orderItem.getStatus()).willReturn(OrderItemStatus.DELIVERED);

		// when & then
		assertThatThrownBy(() -> reviewService.createReview(1L, request))
			.isInstanceOf(BusinessException.class)
			.extracting(ex -> ((BusinessException)ex).getErrorCode())
			.isEqualTo(ReviewErrorCode.REVIEW_NOT_ALLOWED);

		verify(reviewRepository, never()).save(any());
	}

	@Test
	@DisplayName("타인의 주문상품 리뷰 작성 시 ORDER_ITEM_NOT_FOUND 예외")
	void createReview_notOwner_throwsNotFound() {
		// given
		CreateReviewRequest request = new CreateReviewRequest(1001L, 5, "남의 주문");
		givenOrderItem(1L);

		// when & then
		assertThatThrownBy(() -> reviewService.createReview(2L, request))
			.isInstanceOf(BusinessException.class)
			.extracting(ex -> ((BusinessException)ex).getErrorCode())
			.isEqualTo(OrderErrorCode.ORDER_ITEM_NOT_FOUND);

		verify(reviewRepository, never()).save(any());
	}

	@Test
	@DisplayName("상품별 활성 리뷰 페이징 조회")
	void getProductReviews_success() {
		// given
		Pageable pageable = PageRequest.of(0, 10);
		Review review = Review.create(1001L, 2001L, 1L, 4, "괜찮아요.");
		Page<Review> page = new PageImpl<>(List.of(review), pageable, 1);
		given(reviewRepository.findAllByProductIdAndDeletedAtIsNull(2001L, pageable)).willReturn(page);

		// when
		Page<ReviewResponse> result = reviewService.getProductReviews(2001L, pageable);

		// then
		assertThat(result.getTotalElements()).isEqualTo(1);
		assertThat(result.getContent().get(0).getContent()).isEqualTo("괜찮아요.");
	}

	@Test
	@DisplayName("내 리뷰 페이징 조회")
	void getMyReviews_success() {
		// given
		Pageable pageable = PageRequest.of(0, 10);
		Review review = Review.create(1001L, 2001L, 1L, 5, "내 리뷰");
		Page<Review> page = new PageImpl<>(List.of(review), pageable, 1);
		given(reviewRepository.findAllByMemberIdAndDeletedAtIsNull(1L, pageable)).willReturn(page);

		// when
		Page<ReviewResponse> result = reviewService.getMyReviews(1L, pageable);

		// then
		assertThat(result.getTotalElements()).isEqualTo(1);
	}

	@Test
	@DisplayName("리뷰 수정 성공")
	void updateReview_success() {
		// given
		Review review = Review.create(1001L, 2001L, 1L, 3, "수정 전");
		UpdateReviewRequest request = new UpdateReviewRequest(5, "수정 후");
		given(reviewRepository.findByIdAndDeletedAtIsNull(10L)).willReturn(Optional.of(review));

		// when
		ReviewResponse response = reviewService.updateReview(1L, 10L, request);

		// then
		assertThat(response.getRating()).isEqualTo(5);
		assertThat(response.getContent()).isEqualTo("수정 후");
	}

	@Test
	@DisplayName("타인 리뷰 수정 시 REVIEW_FORBIDDEN 예외")
	void updateReview_notOwner_throwsForbidden() {
		// given
		Review review = Review.create(1001L, 2001L, 1L, 3, "원본");
		UpdateReviewRequest request = new UpdateReviewRequest(5, "가로채기");
		given(reviewRepository.findByIdAndDeletedAtIsNull(10L)).willReturn(Optional.of(review));

		// when & then
		assertThatThrownBy(() -> reviewService.updateReview(2L, 10L, request))
			.isInstanceOf(BusinessException.class)
			.extracting(ex -> ((BusinessException)ex).getErrorCode())
			.isEqualTo(ReviewErrorCode.REVIEW_FORBIDDEN);
	}

	@Test
	@DisplayName("존재하지 않거나 삭제된 리뷰 수정 시 REVIEW_NOT_FOUND 예외")
	void updateReview_notFound_throwsNotFound() {
		// given
		UpdateReviewRequest request = new UpdateReviewRequest(5, "수정");
		given(reviewRepository.findByIdAndDeletedAtIsNull(999L)).willReturn(Optional.empty());

		// when & then
		assertThatThrownBy(() -> reviewService.updateReview(1L, 999L, request))
			.isInstanceOf(BusinessException.class)
			.extracting(ex -> ((BusinessException)ex).getErrorCode())
			.isEqualTo(ReviewErrorCode.REVIEW_NOT_FOUND);
	}

	@Test
	@DisplayName("리뷰 삭제 성공 시 softDelete 반영")
	void deleteReview_success() {
		// given
		Review review = Review.create(1001L, 2001L, 1L, 5, "삭제 대상");
		given(reviewRepository.findByIdAndDeletedAtIsNull(10L)).willReturn(Optional.of(review));

		// when
		reviewService.deleteReview(1L, 10L);

		// then
		assertThat(review.isDeleted()).isTrue();
	}

	@Test
	@DisplayName("타인 리뷰 삭제 시 REVIEW_FORBIDDEN 예외")
	void deleteReview_notOwner_throwsForbidden() {
		// given
		Review review = Review.create(1001L, 2001L, 1L, 5, "삭제 대상");
		given(reviewRepository.findByIdAndDeletedAtIsNull(10L)).willReturn(Optional.of(review));

		// when & then
		assertThatThrownBy(() -> reviewService.deleteReview(2L, 10L))
			.isInstanceOf(BusinessException.class)
			.extracting(ex -> ((BusinessException)ex).getErrorCode())
			.isEqualTo(ReviewErrorCode.REVIEW_FORBIDDEN);
	}

	// 해당 고객이 주문한 주문상품(1001)이 조회되도록 설정
	private OrderItem givenOrderItem(Long customerId) {
		OrderItem orderItem = mock(OrderItem.class);
		Order order = mock(Order.class);
		given(orderItem.getOrderId()).willReturn(100L);
		given(order.getCustomerId()).willReturn(customerId);
		given(orderItemRepository.findById(1001L)).willReturn(Optional.of(orderItem));
		given(orderRepository.findById(100L)).willReturn(Optional.of(order));
		return orderItem;
	}
}
