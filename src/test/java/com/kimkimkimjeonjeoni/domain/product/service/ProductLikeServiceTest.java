package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.domain.product.dto.response.ProductLikeResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.entity.ProductLike;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductLikeRepository;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductLikeServiceTest {

	private static final Long CUSTOMER_ID = 5L;
	private static final Long PRODUCT_ID = 100L;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private ProductLikeRepository productLikeRepository;

	@InjectMocks
	private ProductLikeService productLikeService;

	@Test
	@DisplayName("좋아요하면 좋아요 기록을 저장하고 좋아요 수를 원자적으로 1 늘린다")
	void likeProduct_success() {
		givenApprovedProduct();
		given(productLikeRepository.existsByCustomerIdAndProductId(CUSTOMER_ID, PRODUCT_ID)).willReturn(false);
		given(productRepository.increaseLikeCount(PRODUCT_ID)).willReturn(1);
		given(productRepository.findLikeCountById(PRODUCT_ID)).willReturn(1);

		ProductLikeResponse response = productLikeService.likeProduct(CUSTOMER_ID, PRODUCT_ID);

		then(productLikeRepository).should().saveAndFlush(any(ProductLike.class));
		then(productRepository).should().increaseLikeCount(PRODUCT_ID);
		assertThat(response.isLiked()).isTrue();
		assertThat(response.getLikeCount()).isEqualTo(1);
	}

	@Test
	@DisplayName("승인되지 않았거나 없는 상품에 좋아요하면 404를 던지고 저장하지 않는다")
	void likeProduct_notApproved_throws404() {
		given(productRepository.findByIdAndStatusAndDeletedAtIsNull(PRODUCT_ID, ProductStatus.APPROVED))
			.willReturn(Optional.empty());

		assertThatThrownBy(() -> productLikeService.likeProduct(CUSTOMER_ID, PRODUCT_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);
		then(productLikeRepository).should(never()).saveAndFlush(any());
		then(productRepository).should(never()).increaseLikeCount(any());
	}

	@Test
	@DisplayName("이미 좋아요한 상품이면 409를 던지고 좋아요 수를 늘리지 않는다")
	void likeProduct_alreadyLiked_throws409() {
		givenApprovedProduct();
		given(productLikeRepository.existsByCustomerIdAndProductId(CUSTOMER_ID, PRODUCT_ID)).willReturn(true);

		assertThatThrownBy(() -> productLikeService.likeProduct(CUSTOMER_ID, PRODUCT_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_LIKE_ALREADY_EXISTS);
		then(productLikeRepository).should(never()).saveAndFlush(any());
		then(productRepository).should(never()).increaseLikeCount(any());
	}

	@Test
	@DisplayName("동시 요청이 중복 확인을 함께 통과해도 유니크 제약 위반을 409로 바꾸고 좋아요 수를 늘리지 않는다")
	void likeProduct_concurrentDuplicate_throws409() {
		givenApprovedProduct();
		given(productLikeRepository.existsByCustomerIdAndProductId(CUSTOMER_ID, PRODUCT_ID)).willReturn(false);
		given(productLikeRepository.saveAndFlush(any(ProductLike.class)))
			.willThrow(new DataIntegrityViolationException("uk_product_like"));

		assertThatThrownBy(() -> productLikeService.likeProduct(CUSTOMER_ID, PRODUCT_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_LIKE_ALREADY_EXISTS);
		then(productRepository).should(never()).increaseLikeCount(any());
	}

	@Test
	@DisplayName("확인한 뒤 상품이 삭제되거나 승인이 풀려 좋아요 수를 늘리지 못하면 404를 던진다")
	void likeProduct_productBecomesUnavailable_throws404() {
		givenApprovedProduct();
		given(productLikeRepository.existsByCustomerIdAndProductId(CUSTOMER_ID, PRODUCT_ID)).willReturn(false);
		given(productRepository.increaseLikeCount(PRODUCT_ID)).willReturn(0);

		assertThatThrownBy(() -> productLikeService.likeProduct(CUSTOMER_ID, PRODUCT_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);
	}

	@Test
	@DisplayName("좋아요를 취소하면 기록을 지우고 좋아요 수를 원자적으로 1 줄인다")
	void unlikeProduct_success() {
		given(productLikeRepository.deleteByCustomerIdAndProductId(CUSTOMER_ID, PRODUCT_ID)).willReturn(1);
		given(productRepository.findLikeCountById(PRODUCT_ID)).willReturn(0);

		ProductLikeResponse response = productLikeService.unlikeProduct(CUSTOMER_ID, PRODUCT_ID);

		then(productRepository).should().decreaseLikeCount(PRODUCT_ID);
		assertThat(response.isLiked()).isFalse();
		assertThat(response.getLikeCount()).isZero();
	}

	@Test
	@DisplayName("좋아요하지 않은 상품을 취소하면 404를 던지고 좋아요 수를 줄이지 않는다")
	void unlikeProduct_notLiked_throws404() {
		given(productLikeRepository.deleteByCustomerIdAndProductId(CUSTOMER_ID, PRODUCT_ID)).willReturn(0);

		assertThatThrownBy(() -> productLikeService.unlikeProduct(CUSTOMER_ID, PRODUCT_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_LIKE_NOT_FOUND);
		then(productRepository).should(never()).decreaseLikeCount(any());
	}

	private void givenApprovedProduct() {
		Product product = Product.create(1L, 10L, 3L, "반소매 티셔츠", 19000, "설명", 10, null);
		ReflectionTestUtils.setField(product, "id", PRODUCT_ID);
		product.approve();
		given(productRepository.findByIdAndStatusAndDeletedAtIsNull(PRODUCT_ID, ProductStatus.APPROVED))
			.willReturn(Optional.of(product));
	}
}
