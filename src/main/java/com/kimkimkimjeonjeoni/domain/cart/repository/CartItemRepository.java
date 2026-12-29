package com.kimkimkimjeonjeoni.domain.cart.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.cart.entity.CartItem;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

	List<CartItem> findAllByCartIdOrderByIdDesc(Long cartId);

	Optional<CartItem> findByCartIdAndProductId(Long cartId, Long productId);

	Optional<CartItem> findByIdAndCartId(Long id, Long cartId);

	@Modifying
	@Query("delete from CartItem ci where ci.cartId = :cartId")
	void deleteAllByCartId(
		@Param("cartId")
		Long cartId);

	// 같은 장바구니의 다른 상품에 이미 적용한 쿠폰인지 확인
	boolean existsByCartIdAndMemberCouponIdAndIdNot(Long cartId, Long memberCouponId, Long id);

	List<CartItem> findAllByCartIdAndIdInOrderByIdDesc(Long cartId, Collection<Long> ids);

	@Modifying
	@Query("delete from CartItem ci where ci.cartId = :cartId and ci.productId in :productIds")
	void deleteAllByCartIdAndProductIdIn(
		@Param("cartId")
		Long cartId,
		@Param("productIds")
		Collection<Long> productIds);
}
