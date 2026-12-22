package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductRejectRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.AdminProductResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class AdminProductServiceTest {

	private static final Long PRODUCT_ID = 100L;

	@Mock
	private ProductRepository productRepository;

	@InjectMocks
	private AdminProductService adminProductService;

	@Test
	@DisplayName("승인 대기 상품을 승인하면 승인 상태가 된다")
	void approveProduct_pendingProduct_becomesApproved() {
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.of(pendingProduct()));

		AdminProductResponse response = adminProductService.approveProduct(PRODUCT_ID);

		assertThat(response.getStatus()).isEqualTo(ProductStatus.APPROVED);
		assertThat(response.getRejectReason()).isNull();
	}

	@Test
	@DisplayName("승인 대기 상품을 반려하면 반려 상태와 사유가 저장된다")
	void rejectProduct_pendingProduct_savesReason() {
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.of(pendingProduct()));

		AdminProductResponse response = adminProductService.rejectProduct(PRODUCT_ID, rejectRequest("이미지 불량"));

		assertThat(response.getStatus()).isEqualTo(ProductStatus.REJECTED);
		assertThat(response.getRejectReason()).isEqualTo("이미지 불량");
	}

	@Test
	@DisplayName("이미 승인된 상품은 다시 승인하거나 반려할 수 없다 (409)")
	void approveProduct_alreadyApproved_throwsConflict() {
		Product approved = pendingProduct();
		approved.approve();
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.of(approved));

		assertThatThrownBy(() -> adminProductService.approveProduct(PRODUCT_ID))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_PENDING);
		assertThatThrownBy(() -> adminProductService.rejectProduct(PRODUCT_ID, rejectRequest("사유")))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_PENDING);
		assertThat(approved.getStatus()).isEqualTo(ProductStatus.APPROVED);
	}

	@Test
	@DisplayName("반려된 상품은 셀러가 수정해 승인 대기가 되기 전까지 승인할 수 없다")
	void approveProduct_rejectedProduct_throwsConflict() {
		Product rejected = pendingProduct();
		rejected.reject("이미지 불량");
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.of(rejected));

		assertThatThrownBy(() -> adminProductService.approveProduct(PRODUCT_ID))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_PENDING);
	}

	@Test
	@DisplayName("삭제됐거나 없는 상품은 심사할 수 없다 (404)")
	void approveProduct_missingProduct_throwsNotFound() {
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.empty());

		assertThatThrownBy(() -> adminProductService.approveProduct(PRODUCT_ID))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);
	}

	@Test
	@DisplayName("상태를 지정하면 해당 상태의 상품만, 지정하지 않으면 전체 상품을 조회한다")
	void findProductList_filtersByStatusOnlyWhenGiven() {
		PageRequest pageable = PageRequest.of(0, 10);
		given(productRepository.findAllByStatusAndDeletedAtIsNull(ProductStatus.PENDING, pageable))
			.willReturn(new PageImpl<>(List.of(pendingProduct()), pageable, 1));
		given(productRepository.findAllByDeletedAtIsNull(pageable))
			.willReturn(new PageImpl<>(List.of(), pageable, 0));

		PageResponse<AdminProductResponse> pending = adminProductService.findProductList(ProductStatus.PENDING,
			pageable);
		adminProductService.findProductList(null, pageable);

		assertThat(pending.getContent()).extracting("status").containsExactly(ProductStatus.PENDING);
		then(productRepository).should().findAllByDeletedAtIsNull(pageable);
	}

	private Product pendingProduct() {
		Product product = Product.create(1L, 10L, 3L, "반소매 티셔츠", 19000, "설명", 10, null);
		ReflectionTestUtils.setField(product, "id", PRODUCT_ID);
		return product;
	}

	private ProductRejectRequest rejectRequest(String reason) {
		ProductRejectRequest request = new ProductRejectRequest();
		ReflectionTestUtils.setField(request, "reason", reason);
		return request;
	}
}
