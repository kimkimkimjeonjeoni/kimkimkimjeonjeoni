package com.kimkimkimjeonjeoni.domain.cart.service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CartErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.cart.dto.request.CartItemCreateRequest;
import com.kimkimkimjeonjeoni.domain.cart.dto.request.CartItemUpdateRequest;
import com.kimkimkimjeonjeoni.domain.cart.dto.response.CartItemDetailResponse;
import com.kimkimkimjeonjeoni.domain.cart.dto.response.CartItemResponse;
import com.kimkimkimjeonjeoni.domain.cart.dto.response.CartResponse;
import com.kimkimkimjeonjeoni.domain.cart.entity.Cart;
import com.kimkimkimjeonjeoni.domain.cart.entity.CartItem;
import com.kimkimkimjeonjeoni.domain.cart.repository.CartItemRepository;
import com.kimkimkimjeonjeoni.domain.cart.repository.CartRepository;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartService {

	private final CartRepository cartRepository;
	private final CartItemRepository cartItemRepository;
	private final ProductRepository productRepository;
	private final SellerRepository sellerRepository;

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

		List<CartItemDetailResponse> items = cartItems.stream()
			.map(cartItem -> {
				Product product = products.get(cartItem.getProductId());
				Seller seller = sellers.get(product.getSellerId());
				return CartItemDetailResponse.of(cartItem, product, isOnSale(product, seller));
			})
			.toList();
		return CartResponse.from(items);
	}

	// 수량 변경
	@Transactional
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
	@Transactional
	public void removeCartItem(Long customerId, Long cartItemId) {
		cartItemRepository.delete(findCartItem(customerId, cartItemId));
	}

	// 장바구니 비우기
	@Transactional
	public void clearCart(Long customerId) {
		cartRepository.findByCustomerId(customerId)
			.ifPresent(cart -> cartItemRepository.deleteAllByCartId(cart.getId()));
	}

	// 본인 장바구니의 상품만 조회, 남의 상품이면 404
	private CartItem findCartItem(Long customerId, Long cartItemId) {
		return cartRepository.findByCustomerId(customerId)
			.flatMap(cart -> cartItemRepository.findByIdAndCartId(cartItemId, cart.getId()))
			.orElseThrow(() -> new BusinessException(CartErrorCode.CART_ITEM_NOT_FOUND));
	}

	// 이미 담긴 수량과 합쳐 재고를 넘으면 예외 발생
	private void validateStock(Product product, int currentQuantity, int addQuantity) {
		if (addQuantity > product.getStock() - currentQuantity) {
			throw new BusinessException(CartErrorCode.CART_STOCK_EXCEEDED);
		}
	}

	// 판매 중인 상품인지 (승인됨, 삭제되지 않음)
	private boolean isOnSale(Product product, Seller seller) {
		return product.getStatus() == ProductStatus.APPROVED
			&& !product.isDeleted()
			&& seller != null
			&& seller.getStatus() != SellerStatus.SUSPENDED;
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
	public void removeCartItemList(Long customerId, List<Long> cartItemIds) {
		if (cartItemIds.isEmpty()) {
			return;
		}
		cartRepository.findByCustomerId(customerId)
			.ifPresent(cart -> cartItemRepository.deleteAllByCartIdAndIdIn(cart.getId(), cartItemIds));
	}
}
