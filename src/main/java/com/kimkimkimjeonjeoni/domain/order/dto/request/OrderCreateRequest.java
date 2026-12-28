package com.kimkimkimjeonjeoni.domain.order.dto.request;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class OrderCreateRequest {

	@NotEmpty(message = "주문할 장바구니 항목을 1개 이상 선택해주세요.")
	private List<@NotNull(message = "장바구니 항목 ID는 null일 수 없습니다.") Long> cartItemIds;

	private Long platformCouponId;

	@Valid
	private List<@NotNull(message = "쿠폰 변경 항목은 null일 수 없습니다.") OrderSellerCouponUpdateRequest> sellerCoupons;

	// 주문서(미리보기)에서 고객이 확인한 결제 금액
	@NotNull(message = "결제 예정 금액은 필수입니다.")
	private Long expectedPaymentAmount;

	@Size(max = 50, message = "수령인 이름은 50자 이하로 입력해주세요.")
	private String receiverName;

	// 비어 있으면 회원 전화번호를 사용하므로 빈 값도 허용
	@Pattern(regexp = "^\\s*$|^010-\\d{4}-\\d{4}$", message = "전화번호는 010-1234-5678 형식으로 입력해야 합니다.")
	private String receiverPhone;

	@Size(max = 255, message = "배송지는 255자 이하로 입력해주세요.")
	private String deliveryAddress;

	@Size(max = 255, message = "배송 요청사항은 255자 이하로 입력해주세요.")
	private String deliveryRequest;

	@AssertTrue(message = "같은 장바구니 항목이 중복으로 들어왔습니다.")
	public boolean isCartItemIdsUnique() {
		return cartItemIds == null || new HashSet<>(cartItemIds).size() == cartItemIds.size();
	}

	@AssertTrue(message = "같은 상품의 쿠폰을 중복으로 지정할 수 없습니다.")
	public boolean isSellerCouponsUnique() {
		if (sellerCoupons == null) {
			return true;
		}
		List<Long> couponCartItemIds = sellerCoupons.stream()
			.filter(Objects::nonNull)
			.map(OrderSellerCouponUpdateRequest::getCartItemId)
			.toList();
		return couponCartItemIds.stream().distinct().count() == couponCartItemIds.size();
	}

	// 요청 내용의 SHA-256 해시
	public String createHash() {
		List<Long> sortedCartItemIds = cartItemIds.stream().sorted().toList();
		List<String> sortedSellerCoupons = getSellerCoupons().stream()
			.map(coupon -> coupon.getCartItemId() + ":" + coupon.getCustomerCouponId())
			.sorted()
			.toList();
		String content = Arrays.asList(sortedCartItemIds, sortedSellerCoupons, platformCouponId, expectedPaymentAmount,
			receiverName, receiverPhone, deliveryAddress, deliveryRequest).toString();
		try {
			return HexFormat.of().formatHex(
				MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	public List<OrderSellerCouponUpdateRequest> getSellerCoupons() {
		return sellerCoupons == null ? List.of() : sellerCoupons;
	}
}
