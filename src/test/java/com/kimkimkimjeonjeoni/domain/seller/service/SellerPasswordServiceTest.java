package com.kimkimkimjeonjeoni.domain.seller.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.ErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.SellerErrorCode;
import com.kimkimkimjeonjeoni.common.security.jwt.RefreshTokenRepository;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerPasswordUpdateRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerPasswordVerifyRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerPasswordVerifyResponse;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerPasswordResetTokenRepository;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

@SpringBootTest
class SellerPasswordServiceTest {

	private static final String OWNER_PHONE = "010-9999-9999";

	@Autowired
	private SellerAuthService sellerAuthService;

	@Autowired
	private SellerRepository sellerRepository;

	@Autowired
	private SellerPasswordResetTokenRepository sellerPasswordResetTokenRepository;

	@Autowired
	private RefreshTokenRepository refreshTokenRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private Seller seller;

	@BeforeEach
	void setUp() {
		// 아이디, 이메일, 사업자번호는 UNIQUE라서 실행할 때마다 다른 값을 쓴다 (사업자번호 형식 123-45-67890)
		String suffix = String.format("%05d", System.nanoTime() % 100_000L);
		seller = sellerRepository.save(Seller.create("pw" + suffix, "encoded", "pw" + suffix + "@test.com",
			"999-99-" + suffix, "비번", OWNER_PHONE, "서울"));
	}

	@AfterEach
	void tearDown() {
		sellerRepository.deleteById(seller.getId());
	}

	@Test
	@DisplayName("사업자번호, 아이디, 연락처가 모두 맞으면 재설정 토큰을 발급하고 Redis에 셀러 id로 저장한다")
	void verifyPassword_success() {
		SellerPasswordVerifyResponse response = sellerAuthService.verifyPassword(
			verifyRequest(seller.getBusinessNumber(), seller.getLoginId(), OWNER_PHONE));

		assertThat(response.getExpiresIn()).isEqualTo(600);
		assertThat(sellerPasswordResetTokenRepository.findSellerId(response.getResetToken()))
			.contains(seller.getId());
		sellerPasswordResetTokenRepository.remove(response.getResetToken());
	}

	@Test
	@DisplayName("세 값 중 하나라도 다르면 어느 값이 틀렸는지 알려주지 않고 SELLER-001을 던진다")
	void verifyPassword_mismatch() {
		assertErrorCode(() -> sellerAuthService.verifyPassword(
			verifyRequest("000-00-00000", seller.getLoginId(), OWNER_PHONE)), SellerErrorCode.SELLER_NOT_FOUND);
		assertErrorCode(() -> sellerAuthService.verifyPassword(
			verifyRequest(seller.getBusinessNumber(), seller.getLoginId(), "010-0000-0000")),
			SellerErrorCode.SELLER_NOT_FOUND);
		assertErrorCode(() -> sellerAuthService.verifyPassword(
			verifyRequest(seller.getBusinessNumber(), "nobody", OWNER_PHONE)), SellerErrorCode.SELLER_NOT_FOUND);
	}

	@Test
	@DisplayName("재설정 토큰으로 비밀번호를 바꾸면 새 비밀번호로 저장되고, 토큰과 로그인 토큰은 지워진다")
	void updatePassword_success() {
		String resetToken = sellerAuthService.verifyPassword(
			verifyRequest(seller.getBusinessNumber(), seller.getLoginId(), OWNER_PHONE)).getResetToken();
		refreshTokenRepository.save(UserRole.SELLER, seller.getId(), "old-refresh-token");

		sellerAuthService.updatePassword(updateRequest(resetToken, "NewPassw0rd!"));

		Seller updated = sellerRepository.findById(seller.getId()).orElseThrow();
		assertThat(passwordEncoder.matches("NewPassw0rd!", updated.getPassword())).isTrue();
		assertThat(sellerPasswordResetTokenRepository.findSellerId(resetToken)).isEmpty();
		assertThat(refreshTokenRepository.find(UserRole.SELLER, seller.getId())).isEmpty();
	}

	@Test
	@DisplayName("없거나 이미 쓴 재설정 토큰이면 SELLER-010을 던진다")
	void updatePassword_invalidToken() {
		String resetToken = sellerAuthService.verifyPassword(
			verifyRequest(seller.getBusinessNumber(), seller.getLoginId(), OWNER_PHONE)).getResetToken();
		sellerAuthService.updatePassword(updateRequest(resetToken, "NewPassw0rd!"));

		// 한 번 쓴 토큰으로 다시 바꿀 수 없다
		assertErrorCode(() -> sellerAuthService.updatePassword(updateRequest(resetToken, "Another0rd!")),
			SellerErrorCode.INVALID_RESET_TOKEN);
		assertErrorCode(() -> sellerAuthService.updatePassword(updateRequest("no-such-token", "Another0rd!")),
			SellerErrorCode.INVALID_RESET_TOKEN);
	}

	private SellerPasswordUpdateRequest updateRequest(String resetToken, String newPassword) {
		SellerPasswordUpdateRequest request = new SellerPasswordUpdateRequest();
		ReflectionTestUtils.setField(request, "resetToken", resetToken);
		ReflectionTestUtils.setField(request, "newPassword", newPassword);
		return request;
	}

	private SellerPasswordVerifyRequest verifyRequest(String businessNumber, String loginId, String ownerPhone) {
		SellerPasswordVerifyRequest request = new SellerPasswordVerifyRequest();
		ReflectionTestUtils.setField(request, "businessNumber", businessNumber);
		ReflectionTestUtils.setField(request, "loginId", loginId);
		ReflectionTestUtils.setField(request, "ownerPhone", ownerPhone);
		return request;
	}

	private void assertErrorCode(Runnable action, ErrorCode expected) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.satisfies(e -> assertThat(((BusinessException)e).getErrorCode()).isEqualTo(expected));
	}
}
