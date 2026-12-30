package com.kimkimkimjeonjeoni.domain.cart.service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CartErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;
import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.cart.dto.request.CartItemCouponUpdateRequest;
import com.kimkimkimjeonjeoni.domain.cart.dto.request.CartItemCreateRequest;
import com.kimkimkimjeonjeoni.domain.cart.dto.request.CartItemUpdateRequest;
import com.kimkimkimjeonjeoni.domain.cart.dto.response.CartItemDetailResponse;
import com.kimkimkimjeonjeoni.domain.cart.dto.response.CartItemResponse;
import com.kimkimkimjeonjeoni.domain.cart.dto.response.CartResponse;
import com.kimkimkimjeonjeoni.domain.cart.entity.Cart;
import com.kimkimkimjeonjeoni.domain.cart.entity.CartItem;
import com.kimkimkimjeonjeoni.domain.cart.repository.CartItemRepository;
import com.kimkimkimjeonjeoni.domain.cart.repository.CartRepository;
import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CustomerCouponStatus;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CustomerCouponRepository;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;
import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSale;
import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSaleProduct;
import com.kimkimkimjeonjeoni.domain.timesale.repository.TimeSaleProductRepository;
import com.kimkimkimjeonjeoni.domain.timesale.repository.TimeSaleRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartService {

	private final CartRepository cartRepository;
	private final CartItemRepository cartItemRepository;
	private final ProductRepository productRepository;
	private final CustomerCouponRepository customerCouponRepository;
	private final SellerRepository sellerRepository;
	private final BrandRepository brandRepository;
	private final TimeSaleRepository timeSaleRepository;
	private final TimeSaleProductRepository timeSaleProductRepository;

	// 같은 회원의 주문 생성이 동시에 처리되지 않도록 장바구니를 잠금
	@Transactional(propagation = Propagation.MANDATORY)
	public void lockCart(Long customerId) {
		cartRepository.findByCustomerIdForUpdate(customerId);
	}

	// 장바구니 상품 추가 (이미 담긴 상품이면 수량 증가)
	// 잠금을 기다린 뒤 최신 수량을 읽도록 READ_COMMITTED 사용
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public CartItemResponse createCartItem(Long customerId, CartItemCreateRequest request) {
		// 상품 확인 -> 승인 & 삭제X & 셀러 정지X
		Product product = productRepository
			.findApprovedProduct(request.getProductId())
			.orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));

		// 장바구니 준비 -> 없으면 생성 (동시에 담아도 수량이 누락되지 않도록 행을 잠근다)
		Cart cart = cartRepository.findByCustomerIdForUpdate(customerId)
			.orElseGet(() -> cartRepository.save(Cart.create(customerId)));

		// 이미 담은 상품인지 확인
		CartItem cartItem = cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId())
			.orElse(null);

		// 이미 담긴 수량(없으면 0)과 합쳐서 재고 확인
		int currentQuantity = cartItem == null ? 0 : cartItem.getQuantity();
		validateStock(product, currentQuantity, request.getQuantity());

		// 처음 담는 상품이면 새로 저장, 이미 담긴 상품이면 수량 증가
		if (cartItem == null) {
			cartItem = cartItemRepository.save(CartItem.create(cart.getId(), product.getId(), request.getQuantity()));
		} else {
			cartItem.addQuantity(request.getQuantity());
		}

		return CartItemResponse.from(cartItem);
	}

	// 장바구니 조회
	public CartResponse findCart(Long customerId) {
		List<CartItem> cartItems = cartRepository.findByCustomerId(customerId)
			.map(cart -> cartItemRepository.findAllByCartIdOrderByIdDesc(cart.getId()))
			.orElse(List.of());

		List<Long> productIds = cartItems.stream().map(CartItem::getProductId).toList();
		Map<Long, Product> products = productRepository.findAllById(productIds).stream()
			.collect(Collectors.toMap(Product::getId, Function.identity()));

		List<Long> sellerIds = products.values().stream()
			.map(Product::getSellerId)
			.distinct()
			.toList();

		Map<Long, Seller> sellers = sellerRepository.findAllById(sellerIds).stream()
			.collect(Collectors.toMap(Seller::getId, Function.identity()));

		List<Long> brandIds = products.values().stream()
			.map(Product::getBrandId)
			.distinct()
			.toList();

		Map<Long, Brand> brands = brandRepository.findAllById(brandIds).stream()
			.collect(Collectors.toMap(Brand::getId, Function.identity()));

		Map<Long, TimeSaleProduct> timeSales = findTimeSales(products);

		List<Long> memberCouponIds = cartItems.stream()
			.map(CartItem::getMemberCouponId)
			.filter(Objects::nonNull)
			.toList();

		Map<Long, CustomerCoupon> customerCoupons = customerCouponRepository
			.findAllByCustomerIdAndCustomerCouponIds(customerId, memberCouponIds).stream()
			.collect(Collectors.toMap(CustomerCoupon::getId, Function.identity()));

		List<CartItemDetailResponse> items = cartItems.stream()
			.map(cartItem -> {
				Product product = products.get(cartItem.getProductId());
				Seller seller = sellers.get(product.getSellerId());
				Brand brand = brands.get(product.getBrandId());
				CustomerCoupon customerCoupon = customerCoupons.get(cartItem.getMemberCouponId());
				TimeSaleProduct timeSale = timeSales.get(product.getId());
				long amount = findPrice(product, timeSale) * cartItem.getQuantity();
				long discountAmount = calculateDiscount(customerCoupon, amount);
				return CartItemDetailResponse.of(cartItem, product, timeSale, isOnSale(product, seller, brand),
					discountAmount);
			})
			.toList();
		return CartResponse.from(items, hasCouponConflict(items, customerCoupons));
	}

	// 수량 변경
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public CartItemResponse updateCartItemQuantity(Long customerId, Long cartItemId, CartItemUpdateRequest request) {
		CartItem cartItem = findCartItem(customerId, cartItemId);
		Product product = productRepository
			.findApprovedProduct(cartItem.getProductId())
			.orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));

		validateStock(product, 0, request.getQuantity());
		cartItem.updateQuantity(request.getQuantity());
		return CartItemResponse.from(cartItem);
	}

	// 장바구니 상품 삭제
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void removeCartItem(Long customerId, Long cartItemId) {
		cartItemRepository.delete(findCartItem(customerId, cartItemId));
	}

	// 장바구니 비우기
	@Transactional
	public void clearCart(Long customerId) {
		cartRepository.findByCustomerId(customerId)
			.ifPresent(cart -> cartItemRepository.deleteAllByCartId(cart.getId()));
	}

	// 장바구니 상품별 셀러 쿠폰 적용/해제
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public CartItemResponse updateCartItemCoupon(Long customerId, Long cartItemId,
		CartItemCouponUpdateRequest request) {
		CartItem cartItem = findCartItem(customerId, cartItemId);

		if (request.getMemberCouponId() == null) {
			cartItem.updateCoupon(null);
			return CartItemResponse.from(cartItem);
		}

		CustomerCoupon customerCoupon = customerCouponRepository.findById(request.getMemberCouponId())
			.filter(coupon -> coupon.getCustomerId().equals(customerId))
			.orElseThrow(() -> new BusinessException(CouponErrorCode.COUPON_NOT_FOUND));
		Product product = productRepository
			.findApprovedProduct(cartItem.getProductId())
			.orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));

		TimeSaleProduct timeSale = findTimeSales(Map.of(cartItem.getProductId(), product))
			.get(cartItem.getProductId());
		validateCoupon(customerCoupon, product, findPrice(product, timeSale) * cartItem.getQuantity());

		if (cartItemRepository.existsByCartIdAndMemberCouponIdAndIdNot(
			cartItem.getCartId(), request.getMemberCouponId(), cartItem.getId())) {
			throw new BusinessException(CartErrorCode.CART_COUPON_ALREADY_APPLIED);
		}

		cartItem.updateCoupon(request.getMemberCouponId());
		return CartItemResponse.from(cartItem);
	}

	// 본인 장바구니의 상품만 조회, 남의 상품이면 404 (동시 변경을 막기 위해 장바구니를 잠근다)
	private CartItem findCartItem(Long customerId, Long cartItemId) {
		return cartRepository.findByCustomerIdForUpdate(customerId)
			.flatMap(cart -> cartItemRepository.findByIdAndCartId(cartItemId, cart.getId()))
			.orElseThrow(() -> new BusinessException(CartErrorCode.CART_ITEM_NOT_FOUND));
	}

	// 이미 담긴 수량과 합쳐 재고를 넘으면 예외 발생
	private void validateStock(Product product, int currentQuantity, int addQuantity) {
		if (addQuantity > product.getStock() - currentQuantity) {
			throw new BusinessException(CartErrorCode.CART_STOCK_EXCEEDED);
		}
	}

	// 판매 중인 상품인지 (승인됨, 삭제되지 않음, 셀러가 정지되지 않음, 브랜드가 삭제되지 않음)
	private boolean isOnSale(Product product, Seller seller, Brand brand) {
		return product.getStatus() == ProductStatus.APPROVED
			&& !product.isDeleted()
			&& seller != null
			&& seller.getStatus() != SellerStatus.SUSPENDED
			&& brand != null
			&& !brand.isDeleted();
	}

	// 진행 중인 타임세일 중 정가보다 싼 것만 적용, 같은 상품이 여러 개면 가장 싼 가격을 쓴다
	private Map<Long, TimeSaleProduct> findTimeSales(Map<Long, Product> products) {
		LocalDateTime now = LocalDateTime.now();
		List<Long> timeSaleIds = timeSaleRepository
			.findAllByStartAtLessThanEqualAndEndAtGreaterThanEqual(now, now).stream()
			.map(TimeSale::getId)
			.toList();

		return timeSaleProductRepository.findAllByTimeSaleIdIn(timeSaleIds).stream()
			.filter(timeSale -> products.containsKey(timeSale.getProductId()))
			.filter(timeSale -> timeSale.getSalePrice() < products.get(timeSale.getProductId()).getPrice())
			.collect(Collectors.toMap(TimeSaleProduct::getProductId, Function.identity(),
				(first, second) -> first.getSalePrice() <= second.getSalePrice() ? first : second));
	}

	private long findPrice(Product product, TimeSaleProduct timeSale) {
		return timeSale == null ? product.getPrice() : timeSale.getSalePrice();
	}

	// 적용한 쿠폰의 할인 금액, 지금 쓸 수 없는 쿠폰이면 에러 대신 0원
	private long calculateDiscount(CustomerCoupon customerCoupon, long amount) {
		if (customerCoupon == null) {
			return 0;
		}

		Coupon coupon = customerCoupon.getCoupon();
		LocalDateTime now = LocalDateTime.now();

		if (customerCoupon.getStatus() != CustomerCouponStatus.UNUSED
			|| now.isBefore(coupon.getValidStartAt())
			|| now.isAfter(customerCoupon.getExpiresAt())
			|| !coupon.isMinOrderAmountMet(amount)) {
			return 0;
		}
		return coupon.calculateDiscount(amount);
	}

	// 이 상품에 지금 사용할 수 있는 셀러 쿠폰인지 검증
	private void validateCoupon(CustomerCoupon customerCoupon, Product product, long amount) {
		Coupon coupon = customerCoupon.getCoupon();
		LocalDateTime now = LocalDateTime.now();

		if (customerCoupon.getStatus() == CustomerCouponStatus.USED) {
			throw new BusinessException(CouponErrorCode.COUPON_ALREADY_USED);
		}
		if (customerCoupon.getStatus() == CustomerCouponStatus.EXPIRED || now.isAfter(customerCoupon.getExpiresAt())) {
			throw new BusinessException(CouponErrorCode.COUPON_EXPIRED);
		}
		if (now.isBefore(coupon.getValidStartAt())) {
			throw new BusinessException(CouponErrorCode.COUPON_NOT_YET_VALID);
		}
		if (!coupon.isSellerCouponOf(product.getBrandId())) {
			throw new BusinessException(CartErrorCode.CART_COUPON_NOT_APPLICABLE);
		}

		if (!coupon.isMinOrderAmountMet(amount)) {
			throw new BusinessException(CouponErrorCode.COUPON_MIN_ORDER_AMOUNT_NOT_MET);
		}
	}

	// 주문용 장바구니 상품 정보 조회
	public List<CartItemInfo> findCartItemList(Long customerId, List<Long> cartItemIds) {
		Cart cart = cartRepository.findByCustomerId(customerId).orElse(null);
		if (cart == null) {
			return List.of(); // 장바구니가 없으면 빈 목록 반환
		}

		// cartItemIds 비어 있으며 전체 조회
		if (cartItemIds == null || cartItemIds.isEmpty()) {
			return cartItemRepository.findAllByCartIdOrderByIdDesc(cart.getId()).stream()
				.map(CartItemInfo::from)
				.toList();
		}

		// Ids 가 있는 경우
		List<CartItem> cartItems = cartItemRepository.findAllByCartIdAndIdInOrderByIdDesc(cart.getId(), cartItemIds);
		if (cartItems.size() != new HashSet<>(cartItemIds).size()) {
			throw new BusinessException(CartErrorCode.CART_ITEM_NOT_FOUND);
		}

		return cartItems.stream()
			.map(CartItemInfo::from)
			.toList();
	}

	// 결제 완료 후 주문한 상품 장바구니에서 제거
	@Transactional
	public void removeOrderedProductList(Long customerId, List<Long> productIds) {
		if (productIds.isEmpty()) {
			return;
		}
		cartRepository.findByCustomerId(customerId)
			.ifPresent(cart -> cartItemRepository.deleteAllByCartIdAndProductIdIn(cart.getId(), productIds));
	}

	private boolean hasCouponConflict(List<CartItemDetailResponse> items, Map<Long, CustomerCoupon> customerCoupons) {
		List<Coupon> coupons = items.stream()
			.filter(item -> item.getDiscountAmount() > 0)
			.map(item -> customerCoupons.get(item.getMemberCouponId()).getCoupon())
			.toList();
		return coupons.size() > 1 && coupons.stream().anyMatch(coupon -> !coupon.isStackable());
	}
}
