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

	List<CartItem> findAllByCartIdAndIdInOrderByIdDesc(Long cartId, Collection<Long> ids);

	@Modifying
	@Query("delete from CartItem ci where ci.cartId = :cartId AND ci.productId IN :productIds")
	void deleteAllByCartIdAndProductIdIn(
		@Param("cartId")
		Long cartId,
		@Param("productIds")
		List<Long> productIds);
}
