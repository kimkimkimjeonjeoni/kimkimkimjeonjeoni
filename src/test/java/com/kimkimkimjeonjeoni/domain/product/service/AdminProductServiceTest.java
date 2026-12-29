package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductApproveRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductRejectRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.AdminProductResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.entity.ProductReviewHistory;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.event.ProductChangedEvent;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductReviewHistoryRepository;

@ExtendWith(MockitoExtension.class)
class AdminProductServiceTest {

	private static final Long PRODUCT_ID = 100L;
	private static final Long ADMIN_ID = 9L;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private ProductReviewHistoryRepository productReviewHistoryRepository;

	@Mock
	private ApplicationEventPublisher eventPublisher;

	@InjectMocks
	private AdminProductService adminProductService;

	@Test
	@DisplayName("승인 대기 상품을 승인하면 승인 상태가 된다")
	void approveProduct_pendingProduct_becomesApproved() {
		given(productRepository.findByIdForUpdate(PRODUCT_ID)).willReturn(Optional.of(pendingProduct()));

		AdminProductResponse response = adminProductService.approveProduct(ADMIN_ID, PRODUCT_ID, approveRequest(0));

		assertThat(response.getStatus()).isEqualTo(ProductStatus.APPROVED);
		assertThat(response.getRejectReason()).isNull();
		ProductReviewHistory history = savedHistory();
		assertThat(history.getProductId()).isEqualTo(PRODUCT_ID);
		assertThat(history.getAdminId()).isEqualTo(ADMIN_ID);
		assertThat(history.getResult()).isEqualTo(ProductStatus.APPROVED);
		assertThat(history.getRejectReason()).isNull();
		then(eventPublisher).should().publishEvent(new ProductChangedEvent());
	}

	@Test
	@DisplayName("승인 대기 상품을 반려하면 반려 상태와 사유가 저장된다")
	void rejectProduct_pendingProduct_savesReason() {
		given(productRepository.findByIdForUpdate(PRODUCT_ID)).willReturn(Optional.of(pendingProduct()));

		AdminProductResponse response = adminProductService.rejectProduct(ADMIN_ID, PRODUCT_ID,
			rejectRequest("이미지 불량"));

		assertThat(response.getStatus()).isEqualTo(ProductStatus.REJECTED);
		assertThat(response.getRejectReason()).isEqualTo("이미지 불량");
		ProductReviewHistory history = savedHistory();
		assertThat(history.getAdminId()).isEqualTo(ADMIN_ID);
		assertThat(history.getResult()).isEqualTo(ProductStatus.REJECTED);
		assertThat(history.getRejectReason()).isEqualTo("이미지 불량");
		then(eventPublisher).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("이미 승인된 상품은 다시 승인하거나 반려할 수 없다 (409)")
	void approveProduct_alreadyApproved_throwsConflict() {
		Product approved = pendingProduct();
		approved.approve();
		given(productRepository.findByIdForUpdate(PRODUCT_ID)).willReturn(Optional.of(approved));

		assertThatThrownBy(() -> adminProductService.approveProduct(ADMIN_ID, PRODUCT_ID, approveRequest(0)))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_PENDING);
		assertThatThrownBy(() -> adminProductService.rejectProduct(ADMIN_ID, PRODUCT_ID, rejectRequest("사유")))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_PENDING);
		assertThat(approved.getStatus()).isEqualTo(ProductStatus.APPROVED);
		then(productReviewHistoryRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("반려된 상품은 셀러가 수정해 승인 대기가 되기 전까지 승인할 수 없다")
	void approveProduct_rejectedProduct_throwsConflict() {
		Product rejected = pendingProduct();
		rejected.reject("이미지 불량");
		given(productRepository.findByIdForUpdate(PRODUCT_ID)).willReturn(Optional.of(rejected));

		assertThatThrownBy(() -> adminProductService.approveProduct(ADMIN_ID, PRODUCT_ID, approveRequest(0)))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_PENDING);
	}

	@Test
	@DisplayName("삭제됐거나 없는 상품은 심사할 수 없다 (404)")
	void approveProduct_missingProduct_throwsNotFound() {
		given(productRepository.findByIdForUpdate(PRODUCT_ID)).willReturn(Optional.empty());

		assertThatThrownBy(() -> adminProductService.approveProduct(ADMIN_ID, PRODUCT_ID, approveRequest(0)))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);
	}

	@Test
	@DisplayName("관리자가 본 뒤에 셀러가 내용을 바꾸면 승인도 반려도 하지 않고 409를 던진다")
	void reviewProduct_contentChanged_throwsConflict() {
		Product product = pendingProduct();
		int seenVersion = product.getContentVersion();
		product.update("바뀐 이름", null, 3L, null);
		given(productRepository.findByIdForUpdate(PRODUCT_ID)).willReturn(Optional.of(product));

		assertThatThrownBy(
			() -> adminProductService.approveProduct(ADMIN_ID, PRODUCT_ID, approveRequest(seenVersion)))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_CONTENT_CHANGED);
		assertThatThrownBy(() -> adminProductService.rejectProduct(ADMIN_ID, PRODUCT_ID, rejectRequest("사유")))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_CONTENT_CHANGED);
		assertThat(product.getStatus()).isEqualTo(ProductStatus.PENDING);
		then(productReviewHistoryRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("가격·재고 변경이나 내용이 그대로인 저장은 심사를 막지 않는다")
	void approveProduct_priceAndStockChanged_becomesApproved() {
		Product product = pendingProduct();
		int seenVersion = product.getContentVersion();
		product.updatePrice(25000);
		product.updateStock(3);
		product.update(product.getName(), null, product.getCategoryId(), null);
		given(productRepository.findByIdForUpdate(PRODUCT_ID)).willReturn(Optional.of(product));

		AdminProductResponse response = adminProductService.approveProduct(ADMIN_ID, PRODUCT_ID,
			approveRequest(seenVersion));

		assertThat(response.getStatus()).isEqualTo(ProductStatus.APPROVED);
	}

	@Test
	@DisplayName("지정한 승인 상태의 상품만 조회한다")
	void findProductList_filtersByStatus() {
		PageRequest pageable = PageRequest.of(0, 10);
		given(productRepository.findAllByStatusAndDeletedAtIsNull(ProductStatus.PENDING, pageable))
			.willReturn(new PageImpl<>(List.of(pendingProduct()), pageable, 1));

		PageResponse<AdminProductResponse> pending = adminProductService.findProductList(ProductStatus.PENDING,
			pageable);

		assertThat(pending.getContent()).extracting("status").containsExactly(ProductStatus.PENDING);
	}

	private Product pendingProduct() {
		Product product = Product.create(1L, 10L, 3L, "반소매 티셔츠", 19000, "설명", 10, null);
		ReflectionTestUtils.setField(product, "id", PRODUCT_ID);
		return product;
	}

	private ProductApproveRequest approveRequest(int contentVersion) {
		ProductApproveRequest request = new ProductApproveRequest();
		ReflectionTestUtils.setField(request, "contentVersion", contentVersion);
		return request;
	}

	private ProductRejectRequest rejectRequest(String reason) {
		ProductRejectRequest request = new ProductRejectRequest();
		ReflectionTestUtils.setField(request, "reason", reason);
		ReflectionTestUtils.setField(request, "contentVersion", 0);
		return request;
	}

	private ProductReviewHistory savedHistory() {
		ArgumentCaptor<ProductReviewHistory> captor = ArgumentCaptor.forClass(ProductReviewHistory.class);
		then(productReviewHistoryRepository).should().save(captor.capture());
		return captor.getValue();
	}
}
