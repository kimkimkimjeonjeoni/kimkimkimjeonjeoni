package com.kimkimkimjeonjeoni.domain.claim.repository;

import static org.assertj.core.api.Assertions.*;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.claim.dto.request.SellerClaimSearchRequest;
import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimReasonType;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;

// 실제 MySQL 이 필요하다. 테스트가 끝나면 롤백한다
@SpringBootTest
@Transactional
class ClaimRepositoryTest {

	// 다른 데이터와 섞이지 않도록 실제로 없는 브랜드 번호를 쓴다
	private static final Long BRAND_ID = 987_654_321L;
	private static final Long OTHER_BRAND_ID = 987_654_322L;

	@Autowired
	private ClaimRepository claimRepository;

	@Test
	@DisplayName("내 브랜드의 클레임만 최신순으로 조회한다")
	void findSellerClaimList_returnsOwnClaimsInLatestOrder() {
		Claim first = save(BRAND_ID, ClaimType.CANCEL);
		Claim second = save(BRAND_ID, ClaimType.RETURN);
		save(OTHER_BRAND_ID, ClaimType.RETURN);

		assertThat(find(0, 10, null, null)).extracting(Claim::getId).containsExactly(second.getId(), first.getId());
	}

	@Test
	@DisplayName("클레임 유형과 상태로 거를 수 있다")
	void findSellerClaimList_filtersByTypeAndStatus() {
		save(BRAND_ID, ClaimType.CANCEL);
		Claim returned = save(BRAND_ID, ClaimType.RETURN);

		assertThat(find(0, 10, ClaimType.RETURN, null)).extracting(Claim::getId).containsExactly(returned.getId());
		assertThat(find(0, 10, null, ClaimStatus.REQUESTED)).hasSize(2);
		assertThat(find(0, 10, ClaimType.RETURN, ClaimStatus.COMPLETED)).isEmpty();
	}

	@Test
	@DisplayName("페이지를 나누어 조회해도 전체 개수를 알 수 있다")
	void findSellerClaimList_returnsPage() {
		Claim oldest = save(BRAND_ID, ClaimType.CANCEL);
		save(BRAND_ID, ClaimType.CANCEL);
		save(BRAND_ID, ClaimType.CANCEL);

		Page<Claim> page = find(1, 2, null, null);

		assertThat(page).extracting(Claim::getId).containsExactly(oldest.getId());
		assertThat(page.getTotalElements()).isEqualTo(3);
	}

	@Test
	@DisplayName("다른 브랜드의 클레임은 조회되지 않는다")
	void findByIdAndBrandId_otherBrand_returnsEmpty() {
		Claim claim = save(BRAND_ID, ClaimType.RETURN);

		assertThat(claimRepository.findByIdAndBrandId(claim.getId(), BRAND_ID)).isPresent();
		assertThat(claimRepository.findByIdAndBrandId(claim.getId(), OTHER_BRAND_ID)).isEmpty();
	}

	private Page<Claim> find(int page, int size, ClaimType claimType, ClaimStatus status) {
		SellerClaimSearchRequest request = new SellerClaimSearchRequest(page, size, claimType, status);
		return claimRepository.findSellerClaimList(BRAND_ID, claimType, status, request.toPageable());
	}

	private Claim save(Long brandId, ClaimType claimType) {
		return claimRepository.saveAndFlush(
			Claim.create(1L, 1L, brandId, claimType, ClaimReasonType.CHANGE_OF_MIND, null, "서울시", 10_000L,
				UUID.randomUUID().toString(), "hash"));
	}
}
