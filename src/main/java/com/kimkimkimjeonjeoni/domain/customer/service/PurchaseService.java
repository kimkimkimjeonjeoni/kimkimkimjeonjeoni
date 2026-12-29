package com.kimkimkimjeonjeoni.domain.customer.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.entity.PurchaseHistory;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;
import com.kimkimkimjeonjeoni.domain.customer.repository.PurchaseHistoryRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PurchaseService {

	private final CustomerRepository customerRepository;
	private final PurchaseHistoryRepository purchaseHistoryRepository;

	// 구매 실적 반영 = 구매 수동 및 자동 확정일 경우 purchaseHistory 내역을 남기고, 회원 총 실적에 금액을 더한다.
	// 구매 확정 시에만 반영하기 때문에 취소 및 환불은 고려하지 않아도 된다.
	@Transactional
	public void addPurchase(Long customerId, Long orderId, Long orderItemId, long refundableAmount) {

		// 1. 존재하는 customerId 인지 확인 (탈퇴회원은 실적 반영 x -> 주문 확정만 진행)
		// 총 실적 금액이 덮어 씌워질 수 있어 락으로 조회
		Optional<Customer> foundCustomer = customerRepository.findActiveByIdForUpdate(customerId);
		if (foundCustomer.isEmpty()) {
			return;
		}
		Customer customer = foundCustomer.get();

		// 2. 회원 총 실적에 금액 추가
		customer.addPurchaseAmount(refundableAmount);

		// 3. purchaseHistory 생성 및 저장
		PurchaseHistory purchaseHistory = PurchaseHistory.create(customer.getId(), orderId, orderItemId,
			refundableAmount);

		purchaseHistoryRepository.save(purchaseHistory);
	}
}
