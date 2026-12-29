package com.kimkimkimjeonjeoni.domain.seller.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.BrandErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.SellerErrorCode;
import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerSalesItemResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerSalesResponse;
import com.kimkimkimjeonjeoni.domain.seller.enums.SalesPeriod;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerSalesRepository;
import com.kimkimkimjeonjeoni.domain.seller.repository.dto.SalesOrderItem;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SellerSalesService {

	private final SellerSalesRepository sellerSalesRepository;
	private final BrandRepository brandRepository;

	// 셀러 매출: 결제 완료 시각 기준으로 내 브랜드 주문 상품을 모아 기간 단위별로 더한다
	public SellerSalesResponse findSales(Long sellerId, SalesPeriod period, LocalDate from, LocalDate to) {
		if (from.isAfter(to)) {
			throw new BusinessException(SellerErrorCode.INVALID_SALES_PERIOD);
		}
		Long brandId = findMyBrandId(sellerId);

		// 종료일 하루 전체를 넣기 위해 다음 날 0시 전까지 조회한다
		List<SalesOrderItem> orderItems = sellerSalesRepository.findPaidOrderItemList(brandId, from.atStartOfDay(),
			to.plusDays(1).atStartOfDay());

		// 결제일을 기간 라벨로 묶고, 라벨 순서(날짜순)대로 응답하려고 TreeMap에 모은다
		Map<String, List<SalesOrderItem>> orderItemsByLabel = orderItems.stream()
			.collect(Collectors.groupingBy(orderItem -> period.toLabel(orderItem.getPaidAt().toLocalDate()),
				TreeMap::new, Collectors.toList()));

		List<SellerSalesItemResponse> items = orderItemsByLabel.entrySet().stream()
			.map(entry -> SellerSalesItemResponse.of(entry.getKey(), entry.getValue()))
			.toList();
		return SellerSalesResponse.of(period, from, to, items);
	}

	private Long findMyBrandId(Long sellerId) {
		return brandRepository.findBySellerId(sellerId)
			.filter(brand -> !brand.isDeleted())
			.map(Brand::getId)
			.orElseThrow(() -> new BusinessException(BrandErrorCode.BRAND_NOT_FOUND));
	}
}
