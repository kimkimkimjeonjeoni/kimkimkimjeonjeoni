package com.kimkimkimjeonjeoni.domain.coupon.service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;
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

	// 플랫폼 쿠폰 검증
	public void validatePlatformCoupon(Long customerId, Long platformCouponId) {
		// 본인 쿠폰인지 검증
		CustomerCoupon customerCoupon = findCustomerCouponList(customerId, List.of(platformCouponId)).get(0);

		// 사용 가능 여부
		customerCoupon.validateUsable(LocalDateTime.now());
		if (!customerCoupon.getCoupon().isPlatformCoupon()) {
			throw new BusinessException(CouponErrorCode.COUPON_NOT_APPLICABLE);
		}
	}

	// 셀러 쿠폰 검증 : Map<쿠폰 ID, 적용할 상품의 브랜드 ID>
	public void validateSellerCouponList(Long customerId, Map<Long, Long> sellerCouponIds) {

		// 본인 쿠폰인지 검증
		List<CustomerCoupon> customerCoupons = findCustomerCouponList(customerId, sellerCouponIds.keySet());
		LocalDateTime now = LocalDateTime.now();

		// 각 쿠폰 검증 (IssueType + brand)
		for (CustomerCoupon customerCoupon : customerCoupons) {
			customerCoupon.validateUsable(now);
			if (!customerCoupon.getCoupon().isSellerCouponOf(sellerCouponIds.get(customerCoupon.getId()))) {
				throw new BusinessException(CouponErrorCode.COUPON_NOT_APPLICABLE);
			}
		}
	}

	// 셀러 쿠폰을 상품에 적용할 수 있는지 검증 (미리보기 전용)
	public boolean isSellerCouponApplicable(Long customerId, Long customerCouponId, Long brandId, long amount) {
		LocalDateTime now = LocalDateTime.now();
		return customerCouponRepository.findAllByCustomerIdAndCustomerCouponIds(customerId, List.of(customerCouponId))
			.stream()
			.anyMatch(customerCoupon -> customerCoupon.isUsable(now)
				&& customerCoupon.getCoupon().isSellerCouponOf(brandId)
				&& customerCoupon.getCoupon().meetsMinOrderAmount(amount));
	}

	// 함께 사용할 수 없는 쿠폰 검증
	public boolean hasNonStackableCoupon(Long customerId, List<Long> customerCouponIds) {
		return findCustomerCouponList(customerId, customerCouponIds).stream()
			.anyMatch(customerCoupon -> !customerCoupon.getCoupon().isStackable());
	}

	// 할인 계산
	public long calculateDiscount(Long customerCouponId, long amount) {
		CustomerCoupon customerCoupon = customerCouponRepository.findById(customerCouponId)
			.orElseThrow(() -> new BusinessException(CouponErrorCode.COUPON_NOT_FOUND));
		return customerCoupon.getCoupon().calculateDiscount(amount);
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

}
