package com.kimkimkimjeonjeoni.domain.coupon.service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.domain.coupon.dto.info.CouponOrderInfo;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CustomerCouponStatus;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CustomerCouponRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderCouponService {

	private final CustomerCouponRepository customerCouponRepository;

	@PersistenceContext
	private EntityManager entityManager;

	// 주문에 사용할 본인 쿠폰 조회 : Map<회원 쿠폰 ID, 쿠폰>
	public Map<Long, CouponOrderInfo> findCouponOrderInfoMap(Long customerId, Collection<Long> customerCouponIds) {
		return customerCouponRepository.findAllByCustomerIdAndCustomerCouponIds(customerId, customerCouponIds).stream()
			.collect(Collectors.toMap(CustomerCoupon::getId, CouponOrderInfo::from));
	}

	// 주문에 적용한 쿠폰 사용 처리
	@Transactional
	public void useCouponList(Long customerId, List<Long> customerCouponIds, Long orderId) {
		LocalDateTime now = LocalDateTime.now();
		customerCouponIds.stream().sorted().forEach(customerCouponId -> {
			CustomerCoupon customerCoupon = findCustomerCouponList(customerId, List.of(customerCouponId)).get(0);
			entityManager.refresh(customerCoupon, LockModeType.PESSIMISTIC_WRITE);
			customerCoupon.use(orderId, now);
		});
	}

	// 본인 쿠폰 조회 (없거나 남의 쿠폰이면 에러)
	private List<CustomerCoupon> findCustomerCouponList(Long customerId, Collection<Long> customerCouponIds) {
		List<CustomerCoupon> customerCoupons = customerCouponRepository.findAllByCustomerIdAndCustomerCouponIds(
			customerId, customerCouponIds);
		if (customerCoupons.size() != customerCouponIds.size()) {
			throw new BusinessException(CouponErrorCode.COUPON_NOT_FOUND);
		}
		return customerCoupons;
	}

	// 쿠폰 복구
	@Transactional(propagation = Propagation.MANDATORY)
	public void restoreCouponList(Long customerId, Long orderId) {
		LocalDateTime now = LocalDateTime.now();
		customerCouponRepository.findAllByCustomerIdAndOrderIdForUpdate(customerId, orderId)
			.forEach(customerCoupon -> customerCoupon.restore(now));
	}

	// 쿠폰 일부 복구
	@Transactional(propagation = Propagation.MANDATORY)
	public void restoreCouponListByIds(Long customerId, Collection<Long> customerCouponIds) {
		LocalDateTime now = LocalDateTime.now();
		customerCouponIds.stream().sorted().forEach(customerCouponId -> {
			CustomerCoupon customerCoupon = findCustomerCouponList(customerId, List.of(customerCouponId)).get(0);
			entityManager.refresh(customerCoupon, LockModeType.PESSIMISTIC_WRITE);
			customerCoupon.restore(now);
		});
	}

	// 주문서에서 보여 줄 사용 가능한 쿠폰
	public List<CouponOrderInfo> findUsableCouponOrderInfoList(Long customerId) {
		return customerCouponRepository.findAvailableList(customerId, CustomerCouponStatus.UNUSED, LocalDateTime.now())
			.stream()
			.map(CouponOrderInfo::from)
			.toList();
	}
}
