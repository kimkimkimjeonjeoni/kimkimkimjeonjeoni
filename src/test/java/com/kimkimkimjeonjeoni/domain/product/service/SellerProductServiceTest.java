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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.domain.category.entity.Category;
import com.kimkimkimjeonjeoni.domain.category.repository.CategoryRepository;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductCreateRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductPriceUpdateRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductStockUpdateRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductUpdateRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.SellerProductResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.event.ProductChangedEvent;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.product.repository.SellerBrandRepository;

@ExtendWith(MockitoExtension.class)
class SellerProductServiceTest {

	private static final Long SELLER_ID = 1L;
	private static final Long OTHER_SELLER_ID = 2L;
	private static final Long BRAND_ID = 10L;
	private static final Long LEAF_CATEGORY_ID = 3L;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private CategoryRepository categoryRepository;

	@Mock
	private SellerBrandRepository sellerBrandRepository;

	@Mock
	private ApplicationEventPublisher eventPublisher;

	@InjectMocks
	private SellerProductService sellerProductService;

	@Test
	@DisplayName("상품을 등록하면 토큰의 셀러와 그 셀러의 브랜드로 승인 대기 상태가 된다")
	void createProduct_savesPendingProductWithSellerBrand() {
		given(categoryRepository.findById(LEAF_CATEGORY_ID)).willReturn(Optional.of(leafCategory()));
		given(sellerBrandRepository.findBrandIdBySellerId(SELLER_ID)).willReturn(Optional.of(BRAND_ID));
		given(productRepository.save(any(Product.class))).willAnswer(invocation -> invocation.getArgument(0));

		SellerProductResponse response = sellerProductService.createProduct(SELLER_ID,
			createRequest(LEAF_CATEGORY_ID));

		assertThat(response.getStatus()).isEqualTo(ProductStatus.PENDING);
		assertThat(response.getBrandId()).isEqualTo(BRAND_ID);
	}

	@Test
	@DisplayName("브랜드가 없는 셀러가 상품을 등록하면 브랜드를 먼저 생성하라는 404를 던진다")
	void createProduct_sellerWithoutBrand_throwsNotFound() {
		given(categoryRepository.findById(LEAF_CATEGORY_ID)).willReturn(Optional.of(leafCategory()));
		given(sellerBrandRepository.findBrandIdBySellerId(SELLER_ID)).willReturn(Optional.empty());

		assertThatThrownBy(() -> sellerProductService.createProduct(SELLER_ID, createRequest(LEAF_CATEGORY_ID)))
			.extracting("errorCode").isEqualTo(ProductErrorCode.SELLER_BRAND_NOT_FOUND);
		then(productRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("소분류가 아닌 카테고리에는 상품을 등록할 수 없다")
	void createProduct_nonLeafCategory_throwsBadRequest() {
		Category top = category(1L, "상의", null);
		given(categoryRepository.findById(1L)).willReturn(Optional.of(top));

		assertThatThrownBy(() -> sellerProductService.createProduct(SELLER_ID, createRequest(1L)))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_CATEGORY_NOT_LEAF);
		then(productRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("다른 셀러의 상품은 수정할 수 없고 존재 여부를 숨기기 위해 404를 던진다")
	void updateProduct_otherSellersProduct_throwsNotFound() {
		Product othersProduct = product(100L, OTHER_SELLER_ID);
		given(productRepository.findByIdForUpdate(100L)).willReturn(Optional.of(othersProduct));

		assertThatThrownBy(() -> sellerProductService.updateProduct(SELLER_ID, 100L, updateRequest()))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);
		assertThat(othersProduct.getName()).isEqualTo("반소매 티셔츠");
	}

	@Test
	@DisplayName("거절된 상품을 수정하면 다시 승인 대기 상태가 된다")
	void updateProduct_rejectedProduct_becomesPending() {
		Product product = product(100L, SELLER_ID);
		product.reject("상품 설명이 부족합니다.");
		given(productRepository.findByIdForUpdate(100L)).willReturn(Optional.of(product));
		given(categoryRepository.findById(LEAF_CATEGORY_ID)).willReturn(Optional.of(leafCategory()));

		SellerProductResponse response = sellerProductService.updateProduct(SELLER_ID, 100L, updateRequest());

		assertThat(response.getStatus()).isEqualTo(ProductStatus.PENDING);
		assertThat(response.getRejectReason()).isNull();
		assertThat(response.getName()).isEqualTo("오버핏 티셔츠");
	}

	@Test
	@DisplayName("승인된 상품의 내용을 바꾸면 다시 승인 대기 상태가 된다")
	void updateProduct_approvedProductChanged_becomesPending() {
		Product product = product(100L, SELLER_ID);
		product.approve();
		given(productRepository.findByIdForUpdate(100L)).willReturn(Optional.of(product));
		given(categoryRepository.findById(LEAF_CATEGORY_ID)).willReturn(Optional.of(leafCategory()));

		SellerProductResponse response = sellerProductService.updateProduct(SELLER_ID, 100L, updateRequest());

		assertThat(response.getStatus()).isEqualTo(ProductStatus.PENDING);
	}

	@Test
	@DisplayName("승인된 상품을 바뀐 내용 없이 저장하면 승인 상태를 유지한다")
	void updateProduct_approvedProductUnchanged_staysApproved() {
		Product product = product(100L, SELLER_ID);
		product.approve();
		given(productRepository.findByIdForUpdate(100L)).willReturn(Optional.of(product));
		given(categoryRepository.findById(LEAF_CATEGORY_ID)).willReturn(Optional.of(leafCategory()));
		ProductUpdateRequest request = updateRequest();
		ReflectionTestUtils.setField(request, "name", product.getName());
		ReflectionTestUtils.setField(request, "description", product.getDescription());

		SellerProductResponse response = sellerProductService.updateProduct(SELLER_ID, 100L, request);

		assertThat(response.getStatus()).isEqualTo(ProductStatus.APPROVED);
	}

	@Test
	@DisplayName("승인된 상품의 가격이나 재고를 바꿔도 승인 상태를 유지한다")
	void updateProductStock_approvedProduct_staysApproved() {
		Product product = product(100L, SELLER_ID);
		product.approve();
		given(productRepository.findByIdForUpdate(100L)).willReturn(Optional.of(product));

		SellerProductResponse response = sellerProductService.updateProductStock(SELLER_ID, 100L,
			stockUpdateRequest(10, 5));

		assertThat(response.getStatus()).isEqualTo(ProductStatus.APPROVED);
		assertThat(sellerProductService.updateProductPrice(SELLER_ID, 100L, priceUpdateRequest(25000)).getStatus())
			.isEqualTo(ProductStatus.APPROVED);
	}

	@Test
	@DisplayName("가격 수정은 재고를 비교하지 않고 가격만 바꾼다")
	void updateProductPrice_changesOnlyPrice() {
		Product product = product(100L, SELLER_ID);
		given(productRepository.findByIdForUpdate(100L)).willReturn(Optional.of(product));

		SellerProductResponse response = sellerProductService.updateProductPrice(SELLER_ID, 100L,
			priceUpdateRequest(25000));

		assertThat(response.getPrice()).isEqualTo(25000);
		assertThat(response.getStock()).isEqualTo(10);
	}

	@Test
	@DisplayName("설명과 썸네일을 보내지 않으면 기존 값을 유지한다")
	void updateProduct_withoutOptionalFields_keepsExistingValues() {
		Product product = Product.create(SELLER_ID, BRAND_ID, LEAF_CATEGORY_ID, "반소매 티셔츠", 19000, "기존 설명", 10,
			"https://example.com/old.png");
		given(productRepository.findByIdForUpdate(100L)).willReturn(Optional.of(product));
		given(categoryRepository.findById(LEAF_CATEGORY_ID)).willReturn(Optional.of(leafCategory()));

		sellerProductService.updateProduct(SELLER_ID, 100L, updateRequest());

		assertThat(product.getName()).isEqualTo("오버핏 티셔츠");
		assertThat(product.getDescription()).isEqualTo("기존 설명");
		assertThat(product.getThumbnailUrl()).isEqualTo("https://example.com/old.png");
	}

	@Test
	@DisplayName("재고 수정은 재고만 바꾸고 0개면 품절이 된다")
	void updateProductStock_changesOnlyStock() {
		Product product = product(100L, SELLER_ID);
		given(productRepository.findByIdForUpdate(100L)).willReturn(Optional.of(product));

		SellerProductResponse response = sellerProductService.updateProductStock(SELLER_ID, 100L,
			stockUpdateRequest(10, 0));

		assertThat(response.getStock()).isZero();
		assertThat(response.isSoldOut()).isTrue();
		assertThat(response.getPrice()).isEqualTo(19000);
	}

	@Test
	@DisplayName("셀러가 본 재고와 현재 재고가 다르면 수정하지 않고 409를 던진다")
	void updateProductStock_staleStock_throwsConflict() {
		Product product = product(100L, SELLER_ID);
		given(productRepository.findByIdForUpdate(100L)).willReturn(Optional.of(product));

		assertThatThrownBy(() -> sellerProductService.updateProductStock(SELLER_ID, 100L,
			stockUpdateRequest(13, 15)))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_STOCK_CHANGED);
		assertThat(product.getStock()).isEqualTo(10);
	}

	@Test
	@DisplayName("다른 셀러의 상품은 가격이나 재고를 수정할 수 없고 404를 던진다")
	void updateProductStock_otherSellersProduct_throwsNotFound() {
		given(productRepository.findByIdForUpdate(100L)).willReturn(Optional.of(product(100L, OTHER_SELLER_ID)));

		assertThatThrownBy(() -> sellerProductService.updateProductStock(SELLER_ID, 100L,
			stockUpdateRequest(10, 5)))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);
		assertThatThrownBy(
			() -> sellerProductService.updateProductPrice(SELLER_ID, 100L, priceUpdateRequest(25000)))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);
	}

	@Test
	@DisplayName("상품을 삭제하면 소프트 삭제된다")
	void removeProduct_softDeletes() {
		Product product = product(100L, SELLER_ID);
		given(productRepository.findByIdForUpdate(100L)).willReturn(Optional.of(product));

		sellerProductService.removeProduct(SELLER_ID, 100L);

		assertThat(product.isDeleted()).isTrue();
		then(productRepository).should(never()).delete(any());
	}

	@Test
	@DisplayName("상태를 지정하면 해당 상태의 내 상품만 조회한다")
	void findMyProductList_withStatus_filtersByStatus() {
		PageRequest pageable = PageRequest.of(0, 10);
		given(productRepository.findAllBySellerIdAndStatusAndDeletedAtIsNull(SELLER_ID, ProductStatus.REJECTED,
			pageable)).willReturn(new PageImpl<>(java.util.List.of(product(100L, SELLER_ID)), pageable, 1));

		var response = sellerProductService.findMyProductList(SELLER_ID, ProductStatus.REJECTED, pageable);

		assertThat(response.getTotalElements()).isEqualTo(1);
		then(productRepository).should(never()).findAllBySellerIdAndDeletedAtIsNull(any(), any());
	}

	@Test
	@DisplayName("상품 내용을 수정하거나 상품을 삭제하면 검색 캐시를 지우는 이벤트를 발행한다")
	void updateAndRemoveProduct_publishEvent() {
		given(productRepository.findByIdForUpdate(100L)).willReturn(Optional.of(product(100L, SELLER_ID)));
		given(categoryRepository.findById(LEAF_CATEGORY_ID)).willReturn(Optional.of(leafCategory()));

		sellerProductService.updateProduct(SELLER_ID, 100L, updateRequest());
		then(eventPublisher).should(times(1)).publishEvent(new ProductChangedEvent());

		sellerProductService.removeProduct(SELLER_ID, 100L);
		then(eventPublisher).should(times(2)).publishEvent(new ProductChangedEvent());
	}

	@Test
	@DisplayName("재고 수정은 품절 여부가 바뀔 때만 검색 캐시를 지우는 이벤트를 발행한다")
	void updateProductStock_publishesEventOnlyWhenSoldOutChanges() {
		given(productRepository.findByIdForUpdate(100L)).willReturn(Optional.of(product(100L, SELLER_ID)));

		sellerProductService.updateProductStock(SELLER_ID, 100L, stockUpdateRequest(10, 5));
		then(eventPublisher).should(never()).publishEvent(new ProductChangedEvent());

		sellerProductService.updateProductStock(SELLER_ID, 100L, stockUpdateRequest(5, 0));
		then(eventPublisher).should(times(1)).publishEvent(new ProductChangedEvent());

		sellerProductService.updateProductStock(SELLER_ID, 100L, stockUpdateRequest(0, 5));
		then(eventPublisher).should(times(2)).publishEvent(new ProductChangedEvent());
	}

	private Category leafCategory() {
		Category top = category(1L, "상의", null);
		Category middle = category(2L, "티셔츠", top);
		return category(LEAF_CATEGORY_ID, "반소매 티셔츠", middle);
	}

	private Category category(Long id, String name, Category parent) {
		Category category = Category.create(name, parent, 0);
		ReflectionTestUtils.setField(category, "id", id);
		return category;
	}

	private Product product(Long id, Long sellerId) {
		Product product = Product.create(sellerId, BRAND_ID, LEAF_CATEGORY_ID, "반소매 티셔츠", 19000, "설명", 10,
			null);
		ReflectionTestUtils.setField(product, "id", id);
		return product;
	}

	private ProductCreateRequest createRequest(Long categoryId) {
		ProductCreateRequest request = new ProductCreateRequest();
		ReflectionTestUtils.setField(request, "categoryId", categoryId);
		ReflectionTestUtils.setField(request, "name", "반소매 티셔츠");
		ReflectionTestUtils.setField(request, "price", 19000L);
		ReflectionTestUtils.setField(request, "stock", 10);
		return request;
	}

	private ProductPriceUpdateRequest priceUpdateRequest(long price) {
		ProductPriceUpdateRequest request = new ProductPriceUpdateRequest();
		ReflectionTestUtils.setField(request, "price", price);
		return request;
	}

	private ProductStockUpdateRequest stockUpdateRequest(int currentStock, int stock) {
		ProductStockUpdateRequest request = new ProductStockUpdateRequest();
		ReflectionTestUtils.setField(request, "currentStock", currentStock);
		ReflectionTestUtils.setField(request, "stock", stock);
		return request;
	}

	private ProductUpdateRequest updateRequest() {
		ProductUpdateRequest request = new ProductUpdateRequest();
		ReflectionTestUtils.setField(request, "categoryId", LEAF_CATEGORY_ID);
		ReflectionTestUtils.setField(request, "name", "오버핏 티셔츠");
		return request;
	}
}
