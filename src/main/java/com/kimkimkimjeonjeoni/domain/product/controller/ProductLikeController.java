package com.kimkimkimjeonjeoni.domain.product.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.product.dto.response.ProductLikeResponse;
import com.kimkimkimjeonjeoni.domain.product.service.ProductLikeService;

import lombok.RequiredArgsConstructor;

// 좋아요는 GET 이 아니라서 PUBLIC_GET_URLS 와 상관없이 /customer/** 규칙에 따라 고객만 할 수 있다
@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/products/{productId}/likes")
public class ProductLikeController {

	private final ProductLikeService productLikeService;

	@PostMapping
	public ResponseEntity<ApiResponse<ProductLikeResponse>> likeProduct(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long productId) {
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(ApiResponse.created(productLikeService.likeProduct(authUser.getId(), productId)));
	}

	@DeleteMapping
	public ResponseEntity<ApiResponse<ProductLikeResponse>> unlikeProduct(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long productId) {
		return ResponseEntity.ok(ApiResponse.ok(productLikeService.unlikeProduct(authUser.getId(), productId)));
	}
}
