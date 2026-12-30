package com.kimkimkimjeonjeoni.domain.timesale.service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.TimeSaleErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;
import com.kimkimkimjeonjeoni.domain.timesale.dto.info.TimeSaleOrderInfo;
import com.kimkimkimjeonjeoni.domain.timesale.dto.request.TimeSaleCreateRequest;
import com.kimkimkimjeonjeoni.domain.timesale.dto.request.TimeSaleProductCreateRequest;
import com.kimkimkimjeonjeoni.domain.timesale.dto.response.TimeSaleCreateResponse;
import com.kimkimkimjeonjeoni.domain.timesale.dto.response.TimeSaleCurrentResponse;
import com.kimkimkimjeonjeoni.domain.timesale.dto.response.TimeSaleDetailResponse;
import com.kimkimkimjeonjeoni.domain.timesale.dto.response.TimeSaleListResponse;
import com.kimkimkimjeonjeoni.domain.timesale.dto.response.TimeSaleProductResponse;
import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSale;
import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSaleProduct;
import com.kimkimkimjeonjeoni.domain.timesale.repository.TimeSaleProductRepository;
import com.kimkimkimjeonjeoni.domain.timesale.repository.TimeSaleRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TimeSaleService {

	private final TimeSaleRepository timeSaleRepository;
	private final TimeSaleProductRepository timeSaleProductRepository;
	private final ProductRepository productRepository;
	private final SellerRepository sellerRepository;

	// 타임세일 등록 (타임세일 1개 + 상품 여러 개)
	@Transactional
	public TimeSaleCreateResponse createTimeSale(Long adminId, TimeSaleCreateRequest request) {
		if (!request.getStartAt().isBefore(request.getEndAt())) {
			throw new BusinessException(TimeSaleErrorCode.INVALID_TIME_SALE_PERIOD);
		}
		validateDuplicateProduct(request.getProducts());
		validateSalePrice(request.getProducts());

		TimeSale timeSale = timeSaleRepository.save(
			TimeSale.create(request.getName(), request.getStartAt(), request.getEndAt(), adminId));

		List<TimeSaleProduct> timeSaleProducts = request.getProducts().stream()
			.map(product -> TimeSaleProduct.create(timeSale, product.getProductId(), product.getLimitQuantity(),
				product.getSalePrice()))
			.toList();
		timeSaleProductRepository.saveAll(timeSaleProducts);

		return TimeSaleCreateResponse.from(timeSale);
	}

	// 타임세일 목록 (최신 등록순, 페이징)
	public PageResponse<TimeSaleListResponse> findTimeSaleList(Pageable pageable) {
		return PageResponse.from(timeSaleRepository.findAll(pageable), TimeSaleListResponse::from);
	}

	// 타임세일 상세 (관리자용, 숨겨진 상품도 모두 보여 준다)
	public TimeSaleDetailResponse findTimeSale(Long timeSaleId) {
		TimeSale timeSale = timeSaleRepository.findById(timeSaleId)
			.orElseThrow(() -> new BusinessException(TimeSaleErrorCode.TIME_SALE_NOT_FOUND));
		return TimeSaleDetailResponse.of(timeSale,
			timeSaleProductRepository.findAllByTimeSaleIdIn(List.of(timeSaleId)));
	}

	// 진행 중 타임세일 (startAt <= now <= endAt) + 상품별 남은 수량
	public List<TimeSaleCurrentResponse> findCurrentTimeSaleList() {
		LocalDateTime now = LocalDateTime.now();
		List<TimeSale> timeSales = timeSaleRepository.findAllByStartAtLessThanEqualAndEndAtGreaterThanEqual(now, now);
		if (timeSales.isEmpty()) {
			return List.of();
		}

		List<Long> timeSaleIds = timeSales.stream().map(TimeSale::getId).toList();
		List<TimeSaleProduct> timeSaleProducts = timeSaleProductRepository.findAllByTimeSaleIdIn(timeSaleIds);
		Map<Long, Product> visibleProductById = findVisibleProducts(timeSaleProducts);
		Map<Long, List<TimeSaleProductResponse>> productsByTimeSaleId = timeSaleProducts.stream()
			.filter(product -> isOnSale(product, visibleProductById.get(product.getProductId())))
			.collect(Collectors.groupingBy(product -> product.getTimeSale().getId(),
				Collectors.mapping(TimeSaleProductResponse::from, Collectors.toList())));

		return timeSales.stream()
			.map(timeSale -> TimeSaleCurrentResponse.of(timeSale,
				productsByTimeSaleId.getOrDefault(timeSale.getId(), List.of())))
			.toList();
	}

	// 주문용: 상품별 진행 중인 타임세일 (Map<상품 ID, 타임세일 상품 정보>)
	// 같은 상품의 타임세일이 겹치면 수량이 남은 세일을 먼저, 그중 가장 싼 세일을 고른다
	public Map<Long, TimeSaleOrderInfo> findInProgressTimeSaleMap(Collection<Long> productIds, LocalDateTime now) {
		if (productIds.isEmpty()) {
			return Map.of();
		}
		return timeSaleProductRepository.findInProgressListByProductIds(productIds, now).stream()
			.collect(Collectors.toMap(TimeSaleOrderInfo::getProductId, Function.identity(),
				BinaryOperator.minBy(Comparator.comparing(TimeSaleOrderInfo::isSoldOut)
					.thenComparingLong(TimeSaleOrderInfo::getSalePrice))));
	}

	// 고객에게 보여줄 수 있는 상품(승인됨, 삭제 안 됨, 셀러가 정지되지 않음)만 고른다 (상품·셀러 각각 IN 한 번으로 조회)
	// 등록 후 상품이 삭제되거나 승인이 취소되거나 셀러가 정지될 수 있어서 조회할 때마다 현재 상태로 거른다
	private Map<Long, Product> findVisibleProducts(List<TimeSaleProduct> timeSaleProducts) {
		List<Long> productIds = timeSaleProducts.stream().map(TimeSaleProduct::getProductId).distinct().toList();
		List<Product> products = productRepository.findAllById(productIds).stream()
			.filter(product -> !product.isDeleted() && product.getStatus() == ProductStatus.APPROVED)
			.toList();
		Set<Long> suspendedSellerIds = findSuspendedSellerIds(products);
		return products.stream()
			.filter(product -> !suspendedSellerIds.contains(product.getSellerId()))
			.collect(Collectors.toMap(Product::getId, Function.identity()));
	}

	// 등록 후 셀러가 상품 가격을 내려서 타임세일 가격이 같거나 더 비싸졌으면 할인이 아니므로 보여 주지 않는다
	private boolean isOnSale(TimeSaleProduct timeSaleProduct, Product product) {
		return product != null && timeSaleProduct.getSalePrice() < product.getPrice();
	}

	private Set<Long> findSuspendedSellerIds(List<Product> products) {
		List<Long> sellerIds = products.stream().map(Product::getSellerId).distinct().toList();
		if (sellerIds.isEmpty()) {
			return Set.of();
		}
		return new HashSet<>(sellerRepository.findIdsByIdInAndStatus(sellerIds, SellerStatus.SUSPENDED));
	}

	// 상품이 있는지, 승인된 상품인지, 셀러가 정지되지 않았는지, 타임세일 가격이 상품 가격보다 낮은지 확인 (상품은 IN 한 번으로 조회)
	private void validateSalePrice(List<TimeSaleProductCreateRequest> products) {
		List<Long> productIds = products.stream().map(TimeSaleProductCreateRequest::getProductId).toList();
		Map<Long, Product> productById = productRepository.findAllById(productIds).stream()
			.collect(Collectors.toMap(Product::getId, Function.identity()));
		Set<Long> suspendedSellerIds = findSuspendedSellerIds(List.copyOf(productById.values()));

		for (TimeSaleProductCreateRequest request : products) {
			Product product = productById.get(request.getProductId());
			if (product == null || product.isDeleted()) {
				throw new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND);
			}
			if (product.getStatus() != ProductStatus.APPROVED) {
				throw new BusinessException(TimeSaleErrorCode.PRODUCT_NOT_APPROVED);
			}
			if (suspendedSellerIds.contains(product.getSellerId())) {
				throw new BusinessException(TimeSaleErrorCode.SELLER_SUSPENDED);
			}
			if (request.getSalePrice() >= product.getPrice()) {
				throw new BusinessException(TimeSaleErrorCode.INVALID_SALE_PRICE);
			}
		}
	}

	// 요청 안에 같은 상품이 두 번 들어왔는지 확인
	private void validateDuplicateProduct(List<TimeSaleProductCreateRequest> products) {
		Set<Long> productIds = new HashSet<>();
		for (TimeSaleProductCreateRequest product : products) {
			if (!productIds.add(product.getProductId())) {
				throw new BusinessException(TimeSaleErrorCode.DUPLICATE_TIME_SALE_PRODUCT);
			}
		}
	}
}
