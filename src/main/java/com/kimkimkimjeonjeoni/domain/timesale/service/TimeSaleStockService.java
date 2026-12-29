package com.kimkimkimjeonjeoni.domain.timesale.service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.TimeSaleErrorCode;
import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSaleProduct;
import com.kimkimkimjeonjeoni.domain.timesale.repository.TimeSaleProductRepository;

import lombok.RequiredArgsConstructor;

// 타임세일 한정 수량 차감, 복구: 주문 생성·만료 트랜잭션 안에서 불러야 한다 (락이 주문 트랜잭션이 끝날 때까지 유지된다)
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class TimeSaleStockService {

	private final TimeSaleProductRepository timeSaleProductRepository;

	// key = timeSaleProductId, value = 수량. 한 상품이라도 실패하면 예외를 던져 주문 전체를 롤백한다
	public void deductList(Map<Long, Integer> quantities) {
		LocalDateTime now = LocalDateTime.now();
		sortById(quantities).forEach((timeSaleProductId, quantity) -> {
			TimeSaleProduct timeSaleProduct = findForUpdate(timeSaleProductId);
			// 락을 기다리는 동안 타임세일이 끝났을 수 있어서 락을 얻은 뒤에 진행 중인지 확인한다
			timeSaleProduct.getTimeSale().validateInProgress(now);
			timeSaleProduct.deduct(quantity);
		});
	}

	// 주문 만료, 취소 때 되돌린다. 타임세일이 이미 끝났어도 판매 수량은 돌려놓는다
	public void restoreList(Map<Long, Integer> quantities) {
		sortById(quantities).forEach((timeSaleProductId, quantity) -> findForUpdate(timeSaleProductId)
			.restore(quantity));
	}

	private TimeSaleProduct findForUpdate(Long timeSaleProductId) {
		return timeSaleProductRepository.findByIdForUpdate(timeSaleProductId)
			.orElseThrow(() -> new BusinessException(TimeSaleErrorCode.TIME_SALE_PRODUCT_NOT_FOUND));
	}

	// 주문마다 잠그는 순서가 다르면 서로의 락을 기다리는 데드락이 생기므로, 항상 id 순서로 처리한다
	private Map<Long, Integer> sortById(Map<Long, Integer> quantities) {
		return new TreeMap<>(quantities);
	}
}
