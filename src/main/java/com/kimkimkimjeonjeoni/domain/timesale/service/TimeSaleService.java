package com.kimkimkimjeonjeoni.domain.timesale.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.TimeSaleErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.timesale.dto.request.TimeSaleCreateRequest;
import com.kimkimkimjeonjeoni.domain.timesale.dto.request.TimeSaleProductCreateRequest;
import com.kimkimkimjeonjeoni.domain.timesale.dto.response.TimeSaleCreateResponse;
import com.kimkimkimjeonjeoni.domain.timesale.dto.response.TimeSaleListResponse;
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

	// 타임세일 등록 (타임세일 1개 + 상품 여러 개)
	@Transactional
	public TimeSaleCreateResponse createTimeSale(Long adminId, TimeSaleCreateRequest request) {
		if (!request.getStartAt().isBefore(request.getEndAt())) {
			throw new BusinessException(TimeSaleErrorCode.INVALID_TIME_SALE_PERIOD);
		}
		validateDuplicateProduct(request.getProducts());

		TimeSale timeSale = timeSaleRepository.save(
			TimeSale.create(request.getName(), request.getStartAt(), request.getEndAt(), adminId));

		List<TimeSaleProduct> timeSaleProducts = request.getProducts().stream()
			.map(product -> TimeSaleProduct.create(timeSale, product.getProductId(), product.getLimitQuantity()))
			.toList();
		timeSaleProductRepository.saveAll(timeSaleProducts);

		return TimeSaleCreateResponse.from(timeSale);
	}

	// 타임세일 목록 (최신 등록순, 페이징)
	public PageResponse<TimeSaleListResponse> findTimeSaleList(Pageable pageable) {
		return PageResponse.from(timeSaleRepository.findAll(pageable), TimeSaleListResponse::from);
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
