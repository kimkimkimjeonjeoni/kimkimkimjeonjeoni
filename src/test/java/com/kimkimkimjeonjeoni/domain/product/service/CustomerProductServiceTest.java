package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.errorcode.CategoryErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.domain.category.entity.Category;
import com.kimkimkimjeonjeoni.domain.category.repository.CategoryRepository;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductSearchRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.CustomerProductDetailResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.timesale.dto.info.TimeSaleOrderInfo;
import com.kimkimkimjeonjeoni.domain.timesale.service.TimeSaleService;

@ExtendWith(MockitoExtension.class)
class CustomerProductServiceTest {

	@Mock
	private ProductRepository productRepository;

	@Mock
	private CategoryRepository categoryRepository;

	@Mock
	private TimeSaleService timeSaleService;

	@InjectMocks
	private CustomerProductService customerProductService;

	@Test
	@DisplayName("대분류로 조회하면 그 아래 중분류·소분류 카테고리의 승인된 상품을 함께 조회한다")
	@SuppressWarnings("unchecked")
	void findProductList_topCategory_includesDescendants() {
		// 상의(1) > 티셔츠(2) > 반소매(3), 긴소매(4) / 하의(5)
		Category top = category(1L, "상의", null);
		Category middle = category(2L, "티셔츠", top);
		given(categoryRepository.findAll()).willReturn(List.of(top, middle, category(3L, "반소매", middle),
			category(4L, "긴소매", middle), category(5L, "하의", null)));
		PageRequest pageable = PageRequest.of(0, 10, Sort.by("id"));
		given(productRepository.findApprovedProductList(any(), eq(pageable)))
			.willReturn(new PageImpl<>(List.of(), pageable, 0));

		customerProductService.findProductList(1L, pageable);

		ArgumentCaptor<Collection<Long>> captor = ArgumentCaptor.forClass(Collection.class);
		then(productRepository).should()
			.findApprovedProductList(captor.capture(), any());
		assertThat(captor.getValue()).containsExactlyInAnyOrder(1L, 2L, 3L, 4L);
	}

	@Test
	@DisplayName("카테고리 없이 조회하면 승인된 상품 전체를 조회한다")
	void findProductList_withoutCategory_findsAllApproved() {
		PageRequest pageable = PageRequest.of(0, 10, Sort.by("id"));
		given(productRepository.findApprovedProductList(null, pageable))
			.willReturn(new PageImpl<>(List.of(approvedProduct()), pageable, 1));

		assertThat(customerProductService.findProductList(null, pageable).getContent()).hasSize(1);
		then(categoryRepository).should(never()).findAll();
	}

	@Test
	@DisplayName("가격순으로 조회하면 가격이 같은 상품의 순서가 바뀌지 않도록 마지막에 id 정렬을 붙인다")
	void findProductList_sortWithoutId_appendsIdSort() {
		PageRequest expected = PageRequest.of(2, 10, Sort.by("price").and(Sort.by(Sort.Direction.DESC, "id")));
		given(productRepository.findApprovedProductList(null, expected))
			.willReturn(new PageImpl<>(List.of(approvedProduct()), expected, 21));

		assertThat(customerProductService.findProductList(null, PageRequest.of(2, 10, Sort.by("price")))
			.getContent()).hasSize(1);
	}

	@Test
	@DisplayName("없는 카테고리로 조회하면 404를 던진다")
	void findProductList_missingCategory_throwsNotFound() {
		given(categoryRepository.findAll()).willReturn(List.of(category(1L, "상의", null)));

		assertThatThrownBy(() -> customerProductService.findProductList(99L, PageRequest.of(0, 10)))
			.extracting("errorCode").isEqualTo(CategoryErrorCode.CATEGORY_NOT_FOUND);
	}

	@Test
	@DisplayName("허용하지 않은 필드로 정렬하면 쿼리 전에 400을 던진다")
	void findProductList_unsupportedSort_throwsBadRequest() {
		PageRequest pageable = PageRequest.of(0, 10, Sort.by("sellerId"));

		assertThatThrownBy(() -> customerProductService.findProductList(null, pageable))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_INVALID_SORT);
		then(productRepository).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("승인된 상품 상세는 품절 여부와 함께 조회된다")
	void findProduct_approved_returnsDetail() {
		given(productRepository.findApprovedProduct(100L))
			.willReturn(Optional.of(approvedProduct()));

		CustomerProductDetailResponse response = customerProductService.findProduct(100L);

		assertThat(response.getName()).isEqualTo("반소매 티셔츠");
		assertThat(response.isSoldOut()).isFalse();
		assertThat(response.getSalePrice()).isNull();
		assertThat(response.getSaleRemainingQuantity()).isNull();
	}

	@Test
	@DisplayName("타임세일 중인 상품 상세는 정가와 세일가, 남은 수량을 함께 보여준다")
	void findProduct_timeSale_returnsSalePrice() {
		givenTimeSale(15_000, 3);

		CustomerProductDetailResponse response = customerProductService.findProduct(100L);

		assertThat(response.getPrice()).isEqualTo(19_000);
		assertThat(response.getSalePrice()).isEqualTo(15_000);
		assertThat(response.getSaleRemainingQuantity()).isEqualTo(3);
	}

	@Test
	@DisplayName("타임세일 수량이 다 팔리면 남은 수량을 0으로 보여준다")
	void findProduct_timeSaleSoldOut_returnsZeroRemaining() {
		givenTimeSale(15_000, 0);

		CustomerProductDetailResponse response = customerProductService.findProduct(100L);

		assertThat(response.getSalePrice()).isEqualTo(15_000);
		assertThat(response.getSaleRemainingQuantity()).isZero();
	}

	@Test
	@DisplayName("세일가가 정가보다 싸지 않으면 타임세일을 보여주지 않는다")
	void findProduct_timeSaleNotCheaper_hidesSale() {
		givenTimeSale(19_000, 3);

		assertThat(customerProductService.findProduct(100L).getSalePrice()).isNull();
	}

	@Test
	@DisplayName("재고가 0인 상품 상세는 품절로 조회된다")
	void findProduct_noStock_isSoldOut() {
		Product product = approvedProduct();
		product.updateStock(0);
		given(productRepository.findApprovedProduct(100L))
			.willReturn(Optional.of(product));

		assertThat(customerProductService.findProduct(100L).isSoldOut()).isTrue();
	}

	@Test
	@DisplayName("승인되지 않았거나 삭제된 상품 상세는 404를 던진다")
	void findProduct_notApproved_throwsNotFound() {
		given(productRepository.findApprovedProduct(100L))
			.willReturn(Optional.empty());

		assertThatThrownBy(() -> customerProductService.findProduct(100L))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_NOT_FOUND);
	}

	@Test
	@DisplayName("검색어 앞뒤 공백은 지우고, 카테고리를 고르면 하위 카테고리까지 검색한다")
	void findProductSearchList_trimsKeywordAndIncludesDescendants() {
		Category top = category(1L, "상의", null);
		Category middle = category(2L, "티셔츠", top);
		given(categoryRepository.findAll()).willReturn(List.of(top, middle, category(5L, "하의", null)));
		PageRequest pageable = PageRequest.of(0, 10);
		given(productRepository.findApprovedProductList("반소매", List.of(1L, 2L), 10L, 1000L, 20000L, pageable))
			.willReturn(new PageImpl<>(List.of(approvedProduct()), pageable, 1));

		assertThat(customerProductService.findProductSearchList(
			searchRequest("  반소매 ", 1L, 10L, 1000L, 20000L), pageable).getContent()).hasSize(1);
	}

	@Test
	@DisplayName("최소 가격이 최대 가격보다 크면 쿼리 전에 400을 던진다")
	void findProductSearchList_invalidPriceRange_throwsBadRequest() {
		ProductSearchRequest request = searchRequest("티셔츠", null, null, 20000L, 10000L);

		assertThatThrownBy(() -> customerProductService.findProductSearchList(request, PageRequest.of(0, 10)))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_INVALID_PRICE_RANGE);
		then(productRepository).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("검색도 허용하지 않은 필드로 정렬하면 400을 던진다")
	void findProductSearchList_unsupportedSort_throwsBadRequest() {
		ProductSearchRequest request = searchRequest("티셔츠", null, null, null, null);

		assertThatThrownBy(() -> customerProductService.findProductSearchList(request,
			PageRequest.of(0, 10, Sort.by("sellerId"))))
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_INVALID_SORT);
		then(productRepository).shouldHaveNoInteractions();
	}

	private ProductSearchRequest searchRequest(String keyword, Long categoryId, Long brandId, Long minPrice,
		Long maxPrice) {
		ProductSearchRequest request = new ProductSearchRequest();
		request.setKeyword(keyword);
		request.setCategoryId(categoryId);
		request.setBrandId(brandId);
		request.setMinPrice(minPrice);
		request.setMaxPrice(maxPrice);
		return request;
	}

	private Product approvedProduct() {
		Product product = Product.create(1L, 10L, 3L, "반소매 티셔츠", 19000, "설명", 10, null);
		ReflectionTestUtils.setField(product, "id", 100L);
		product.approve();
		return product;
	}

	private Category category(Long id, String name, Category parent) {
		Category category = Category.create(name, parent, 0);
		ReflectionTestUtils.setField(category, "id", id);
		return category;
	}

	private void givenTimeSale(long salePrice, int remainingQuantity) {
		given(productRepository.findApprovedProduct(100L)).willReturn(Optional.of(approvedProduct()));
		given(timeSaleService.findInProgressTimeSaleMap(eq(List.of(100L)), any()))
			.willReturn(Map.of(100L, new TimeSaleOrderInfo(1L, 100L, salePrice, remainingQuantity)));
	}
}
