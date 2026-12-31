package com.kimkimkimjeonjeoni.domain.claim.dto.request;

import java.util.Set;

import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class SellerClaimStatusUpdateRequest {

	// 셀러가 바꿀 수 있는 상태
	private static final Set<ClaimStatus> CHANGEABLE_STATUSES = Set.of(
		ClaimStatus.APPROVED, ClaimStatus.PICKING_UP, ClaimStatus.INSPECTING, ClaimStatus.REJECTED,
		ClaimStatus.COMPLETED);

	@NotNull(message = "변경할 상태는 필수입니다.")
	private ClaimStatus status;

	// 거절할 때만 필수
	@Size(max = 500, message = "거절 사유는 500자 이하여야 합니다.")
	private String rejectReason;

	@AssertTrue(message = "APPROVED, PICKING_UP, INSPECTING, REJECTED, COMPLETED로만 변경할 수 있습니다.")
	public boolean isChangeableStatus() {
		return status == null || CHANGEABLE_STATUSES.contains(status);
	}
}
