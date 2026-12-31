package com.kimkimkimjeonjeoni.domain.claim.service;

import static org.assertj.core.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ClaimErrorCode;
import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.SellerClaimStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimReasonType;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;
import com.kimkimkimjeonjeoni.domain.claim.repository.ClaimRepository;

// 실제 MySQL 이 필요하다. 여러 트랜잭션을 커밋하므로 이 테스트가 만든 데이터는 직접 지운다
@SpringBootTest
class SellerClaimStatusUpdateTest {

	// 다른 데이터와 섞이지 않도록 실제로 없는 셀러 번호를 쓴다
	private static final Long SELLER_ID = 987_654_398L;
	private static final Long OTHER_BRAND_ID = 987_654_398L;

	@Autowired
	private SellerClaimService sellerClaimService;
	@Autowired
	private ClaimRepository claimRepository;
	@Autowired
	private BrandRepository brandRepository;

	private Long brandId;
	private Long claimId;

	@BeforeEach
	void setUp() {
		String unique = UUID.randomUUID().toString().substring(0, 12);
		brandId = brandRepository.save(Brand.create("브랜드" + unique, SELLER_ID)).getId();
		claimId = saveClaim(brandId, ClaimType.RETURN);
	}

	@AfterEach
	void tearDown() {
		claimRepository.deleteAll(claimRepository.findAll().stream()
			.filter(claim -> List.of(brandId, OTHER_BRAND_ID).contains(claim.getBrandId()))
			.toList());
		brandRepository.deleteById(brandId);
	}

	@Test
	@DisplayName("승인, 수거, 검수 순서로 변경한 상태가 DB에 저장된다")
	void updateClaimStatus_isPersisted() {
		for (ClaimStatus status : List.of(ClaimStatus.APPROVED, ClaimStatus.PICKING_UP, ClaimStatus.INSPECTING)) {
			update(claimId, status, null);
			assertThat(findClaim().getStatus()).isEqualTo(status);
		}
	}

	@Test
	@DisplayName("거절하면 거절 사유가 함께 저장된다")
	void reject_savesReason() {
		update(claimId, ClaimStatus.REJECTED, "사용한 흔적이 있어요");

		assertThat(findClaim().getStatus()).isEqualTo(ClaimStatus.REJECTED);
		assertThat(findClaim().getRejectReason()).isEqualTo("사용한 흔적이 있어요");
	}

	@Test
	@DisplayName("거절 사유가 없으면 400이고 상태는 그대로다")
	void reject_withoutReason_throws() {
		assertFails(claimId, ClaimStatus.REJECTED, " ", ClaimErrorCode.REJECT_REASON_REQUIRED);

		assertThat(findClaim().getStatus()).isEqualTo(ClaimStatus.REQUESTED);
	}

	@Test
	@DisplayName("순서를 건너뛰거나 취소 클레임을 변경하면 409")
	void invalidTransition_throws() {
		assertFails(claimId, ClaimStatus.INSPECTING, null, ClaimErrorCode.INVALID_CLAIM_STATUS);

		Long cancelClaimId = saveClaim(brandId, ClaimType.CANCEL);
		assertFails(cancelClaimId, ClaimStatus.APPROVED, null, ClaimErrorCode.INVALID_CLAIM_STATUS);
	}

	@Test
	@DisplayName("다른 브랜드의 클레임이면 404")
	void otherBrand_throws() {
		Long otherClaimId = saveClaim(OTHER_BRAND_ID, ClaimType.RETURN);

		assertFails(otherClaimId, ClaimStatus.APPROVED, null, ClaimErrorCode.CLAIM_NOT_FOUND);
	}

	@Test
	@DisplayName("같은 클레임을 동시에 10번 승인해도 한 번만 성공한다")
	void concurrentApprove_onlyOneSucceeds() throws Exception {
		Callable<String> approve = () -> {
			try {
				update(claimId, ClaimStatus.APPROVED, null);
				return "성공";
			} catch (BusinessException e) {
				return e.getErrorCode().getCode();
			}
		};
		ExecutorService executor = Executors.newFixedThreadPool(10);
		try {
			List<String> results = new ArrayList<>();
			for (Future<String> future : executor.invokeAll(IntStream.range(0, 10).mapToObj(i -> approve).toList())) {
				results.add(future.get());
			}
			assertThat(results).containsOnlyOnce("성공");
			assertThat(results).filteredOn(ClaimErrorCode.INVALID_CLAIM_STATUS.getCode()::equals).hasSize(9);
		} finally {
			executor.shutdownNow();
		}
	}

	private void assertFails(Long id, ClaimStatus status, String rejectReason, ClaimErrorCode errorCode) {
		assertThatThrownBy(() -> update(id, status, rejectReason)).extracting("errorCode").isEqualTo(errorCode);
	}

	private void update(Long id, ClaimStatus status, String rejectReason) {
		SellerClaimStatusUpdateRequest request = new SellerClaimStatusUpdateRequest();
		ReflectionTestUtils.setField(request, "status", status);
		ReflectionTestUtils.setField(request, "rejectReason", rejectReason);
		sellerClaimService.updateClaimStatus(SELLER_ID, id, request);
	}

	private Claim findClaim() {
		return claimRepository.findById(claimId).orElseThrow();
	}

	private Long saveClaim(Long claimBrandId, ClaimType claimType) {
		return claimRepository.save(Claim.create(1L, 1L, claimBrandId, claimType, ClaimReasonType.DEFECT, null, "서울시",
			10_000L, UUID.randomUUID().toString(), "hash")).getId();
	}
}
