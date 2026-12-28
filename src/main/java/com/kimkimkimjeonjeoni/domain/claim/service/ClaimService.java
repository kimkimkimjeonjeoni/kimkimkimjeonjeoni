package com.kimkimkimjeonjeoni.domain.claim.service;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.repository.ClaimItemRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClaimService {

	private final ClaimItemRepository claimItemRepository;

	// 진행 중인 클레임
	private static final Set<ClaimStatus> ACTIVE_STATUSES = Arrays.stream(ClaimStatus.values())
		.filter(ClaimStatus::isActive)
		.collect(Collectors.toUnmodifiableSet());

	// 기능 : 주문 상품에 진행 중인 클레임 있는지
	public boolean hasActiveClaim(Long orderItemId) {
		return claimItemRepository.existsByOrderItemIdAndClaimStatusIn(orderItemId, ACTIVE_STATUSES);
	}

	// 기능 : 주문 상품 중 진행 중인 클레임 있는 상품 ID
	public Set<Long> findActiveClaimOrderItemIds(Collection<Long> orderItemIds) {
		if (orderItemIds.isEmpty()) {
			return Set.of();
		}
		return new HashSet<>(claimItemRepository.findOrderItemIdListByClaimStatusIn(orderItemIds, ACTIVE_STATUSES));
	}

}
