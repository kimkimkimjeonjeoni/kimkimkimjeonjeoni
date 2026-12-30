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

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;

// 타임세일 한정 수량 차감, 복구: 주문 생성 및 만료 트랜잭션 안에서 불러야 한다 (락이 주문 트랜잭션이 끝날 때까지 유지된다)
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TimeSaleStockService {

	private final TimeSaleProductRepository timeSaleProductRepository;

	@PersistenceContext
	private EntityManager entityManager;

	// key = timeSaleProductId, value = 수량. 한 상품이라도 실패하면 예외를 던져 주문 전체를 롤백한다
	@Transactional(propagation = Propagation.MANDATORY)
	public void deductList(Map<Long, Integer> quantities) {
		sortById(quantities).forEach((timeSaleProductId, quantity) -> {
			TimeSaleProduct timeSaleProduct = findForUpdate(timeSaleProductId);
			// 락을 기다리는 동안 타임세일이 끝났을 수 있어서 락을 얻은 뒤의 시각으로 확인한다
			timeSaleProduct.getTimeSale().validateInProgress(LocalDateTime.now());
			timeSaleProduct.deduct(quantity);
		});
	}

	// 주문 만료, 취소 때 되돌린다. 타임세일이 이미 끝났어도 판매 수량은 돌려놓는다
	@Transactional(propagation = Propagation.MANDATORY)
	public void restoreList(Map<Long, Integer> quantities) {
		sortById(quantities).forEach((timeSaleProductId, quantity) -> findForUpdate(timeSaleProductId)
			.restore(quantity));
	}

	// 주문 트랜잭션이 이 상품을 먼저 조회해 뒀다면 영속성 컨텍스트에 예전 판매 수량이 남아 있다.
	// refresh(PESSIMISTIC_WRITE)는 SELECT ... FOR UPDATE 로 행을 잠그면서 DB의 최신 값으로 덮어쓴다
	private TimeSaleProduct findForUpdate(Long timeSaleProductId) {
		TimeSaleProduct timeSaleProduct = timeSaleProductRepository.findById(timeSaleProductId)
			.orElseThrow(() -> new BusinessException(TimeSaleErrorCode.TIME_SALE_PRODUCT_NOT_FOUND));
		// refresh는 아직 DB에 반영 안 된 변경을 덮어쓰므로, 같은 트랜잭션에서 앞서 차감한 값을 먼저 반영한다
		entityManager.flush();
		entityManager.refresh(timeSaleProduct, LockModeType.PESSIMISTIC_WRITE);
		return timeSaleProduct;
	}

	// 주문마다 잠그는 순서가 다르면 서로의 락을 기다리는 데드락이 생기므로, 항상 id 순서로 처리한다
	private Map<Long, Integer> sortById(Map<Long, Integer> quantities) {
		return new TreeMap<>(quantities);
	}
}
