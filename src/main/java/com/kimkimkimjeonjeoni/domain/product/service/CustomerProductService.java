package com.kimkimkimjeonjeoni.domain.product.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CategoryErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.category.entity.Category;
import com.kimkimkimjeonjeoni.domain.category.repository.CategoryRepository;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductSearchRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.CustomerProductDetailResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.response.CustomerProductResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.timesale.dto.info.TimeSaleOrderInfo;
import com.kimkimkimjeonjeoni.domain.timesale.service.TimeSaleService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerProductService {

	// 최신순(id), 가격순(price), 인기순(likeCount)만 허용한다
	private static final Set<String> SORTABLE_PROPERTIES = Set.of("id", "price", "likeCount");

	private final ProductRepository productRepository;
	private final CategoryRepository categoryRepository;
	private final TimeSaleService timeSaleService;

	// 승인된 상품만 보여준다. 카테고리를 고르면 그 아래 모든 소분류의 상품을 함께 조회한다
	public PageResponse<CustomerProductResponse> findProductList(Long categoryId, Pageable pageable) {
		validateSort(pageable.getSort());
		Pageable stablePageable = withIdTieBreaker(pageable);
		List<Long> categoryIds = categoryId == null ? null : findSelfAndDescendantIds(categoryId);
		Page<Product> products = productRepository.findApprovedProductList(categoryIds, stablePageable);
		return PageResponse.from(products, CustomerProductResponse::from);
	}

	// 승인 전·반려·삭제된 상품과 정지된 셀러의 상품은 고객에게 없는 상품과 같다
	public CustomerProductDetailResponse findProduct(Long productId) {
		Product product = productRepository.findApprovedProduct(productId)
			.orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));
		return CustomerProductDetailResponse.from(product, findTimeSale(product));
	}

	// 주문과 같은 기준으로 타임세일을 고른다. 세일가가 정가보다 싸지 않으면 할인이 아니므로 적용하지 않는다
	private TimeSaleOrderInfo findTimeSale(Product product) {
		TimeSaleOrderInfo timeSale = timeSaleService
			.findInProgressTimeSaleMap(List.of(product.getId()), LocalDateTime.now())
			.get(product.getId());
		return timeSale != null && timeSale.getSalePrice() < product.getPrice() ? timeSale : null;
	}

	// 상품명에 검색어가 포함된 승인 상품을 찾고, 카테고리·브랜드·가격 조건은 값이 있을 때만 적용한다
	public PageResponse<CustomerProductResponse> findProductSearchList(ProductSearchRequest request,
		Pageable pageable) {
		validateSort(pageable.getSort());
		if (request.hasInvalidPriceRange()) {
			throw new BusinessException(ProductErrorCode.PRODUCT_INVALID_PRICE_RANGE);
		}
		List<Long> categoryIds = request.getCategoryId() == null
			? null
			: findSelfAndDescendantIds(request.getCategoryId());
		Page<Product> products = productRepository.findApprovedProductList(request.getKeyword().trim(), categoryIds,
			request.getBrandId(), request.getMinPrice(), request.getMaxPrice(), pageable);
		return PageResponse.from(products, CustomerProductResponse::from);
	}

	private void validateSort(Sort sort) {
		for (Sort.Order order : sort) {
			if (!SORTABLE_PROPERTIES.contains(order.getProperty())) {
				throw new BusinessException(ProductErrorCode.PRODUCT_INVALID_SORT);
			}
		}
	}

	// 가격이나 좋아요 수가 같은 상품이 페이지마다 중복되거나 빠지지 않도록 마지막에 id 로 순서를 고정한다
	private Pageable withIdTieBreaker(Pageable pageable) {
		Sort sort = pageable.getSort();
		if (sort.getOrderFor("id") != null) {
			return pageable;
		}
		return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
			sort.and(Sort.by(Sort.Direction.DESC, "id")));
	}

	// 카테고리는 최대 3단계라 개수가 적어서 한 번에 읽고 메모리에서 하위 카테고리를 찾는다
	private List<Long> findSelfAndDescendantIds(Long categoryId) {
		List<Category> categories = categoryRepository.findAll();
		if (categories.stream().noneMatch(category -> category.getId().equals(categoryId))) {
			throw new BusinessException(CategoryErrorCode.CATEGORY_NOT_FOUND);
		}
		Map<Long, List<Long>> childIdsByParentId = categories.stream()
			.filter(category -> category.getParentId() != null)
			.collect(Collectors.groupingBy(Category::getParentId,
				Collectors.mapping(Category::getId, Collectors.toList())));

		List<Long> ids = new ArrayList<>();
		List<Long> current = List.of(categoryId);
		while (!current.isEmpty()) {
			ids.addAll(current);
			current = current.stream()
				.flatMap(id -> childIdsByParentId.getOrDefault(id, List.of()).stream())
				.toList();
		}
		return ids;
	}

	// 상품 + 브랜드 매핑
	public Map<Long, ProductOrderInfo> findProductOrderInfoMap(List<Long> productIds) {
		return productRepository.findAllOrderInfoByIdWithBrand(productIds, ProductStatus.APPROVED).stream()
			.collect(Collectors.toMap(ProductOrderInfo::getProductId, Function.identity()));
	}
}
