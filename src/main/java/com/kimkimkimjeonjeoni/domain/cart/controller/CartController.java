package com.kimkimkimjeonjeoni.domain.cart.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.cart.dto.request.CartItemCouponUpdateRequest;
import com.kimkimkimjeonjeoni.domain.cart.dto.request.CartItemCreateRequest;
import com.kimkimkimjeonjeoni.domain.cart.dto.request.CartItemUpdateRequest;
import com.kimkimkimjeonjeoni.domain.cart.dto.response.CartItemResponse;
import com.kimkimkimjeonjeoni.domain.cart.dto.response.CartResponse;
import com.kimkimkimjeonjeoni.domain.cart.service.CartService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/cart")
public class CartController {

	private final CartService cartService;

	// 장바구니 조회
	@GetMapping
	public ResponseEntity<ApiResponse<CartResponse>> findCart(
		@AuthenticationPrincipal
		AuthUser authUser) {
		return ResponseEntity.ok(ApiResponse.ok(cartService.findCart(authUser.getId())));
	}

	// 장바구니 상품 추가
	@PostMapping("/items")
	public ResponseEntity<ApiResponse<CartItemResponse>> createCartItem(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		CartItemCreateRequest request) {
		CartItemResponse response = cartService.createCartItem(authUser.getId(), request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
	}

	// 장바구니 상품 수량 변경
	@PatchMapping("/items/{cartItemId}")
	public ResponseEntity<ApiResponse<CartItemResponse>> updateCartItemQuantity(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long cartItemId,
		@Valid
		@RequestBody
		CartItemUpdateRequest request) {
		CartItemResponse response = cartService.updateCartItemQuantity(authUser.getId(), cartItemId, request);
		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 장바구니 상품 삭제
	@DeleteMapping("/items/{cartItemId}")
	public ResponseEntity<ApiResponse<Void>> removeCartItem(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long cartItemId) {
		cartService.removeCartItem(authUser.getId(), cartItemId);
		return ResponseEntity.ok(ApiResponse.ok(null));
	}

	// 장바구니 비우기
	@DeleteMapping
	public ResponseEntity<ApiResponse<Void>> clearCart(
		@AuthenticationPrincipal
		AuthUser authUser) {
		cartService.clearCart(authUser.getId());
		return ResponseEntity.ok(ApiResponse.ok(null));
	}

	// 장바구니 상품별 셀러 쿠폰 적용/해제
	@PatchMapping("/items/{cartItemId}/coupon")
	public ResponseEntity<ApiResponse<CartItemResponse>> updateCartItemCoupon(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long cartItemId,
		@Valid
		@RequestBody
		CartItemCouponUpdateRequest request) {
		CartItemResponse response = cartService.updateCartItemCoupon(authUser.getId(), cartItemId, request);
		return ResponseEntity.ok(ApiResponse.ok(response));
	}
}
