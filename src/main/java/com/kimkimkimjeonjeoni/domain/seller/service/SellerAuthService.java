package com.kimkimkimjeonjeoni.domain.seller.service;

import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AuthErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.SellerErrorCode;
import com.kimkimkimjeonjeoni.common.security.LoginAttemptPolicy;
import com.kimkimkimjeonjeoni.common.security.LoginAttemptRepository;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.common.security.jwt.RefreshTokenRepository;
import com.kimkimkimjeonjeoni.common.security.jwt.RefreshTokenValidator;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerLoginRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerLogoutRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerPasswordUpdateRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerPasswordVerifyRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerReissueRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerSignupRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerLoginResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerPasswordVerifyResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerReissueResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerSignupResponse;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerPasswordResetTokenRepository;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SellerAuthService {

	private final SellerRepository sellerRepository;
	private final RefreshTokenRepository refreshTokenRepository;
	private final SellerPasswordResetTokenRepository sellerPasswordResetTokenRepository;
	private final LoginAttemptRepository loginAttemptRepository;
	private final RefreshTokenValidator refreshTokenValidator;
	private final PasswordEncoder passwordEncoder;
	private final JwtUtil jwtUtil;

	private String dummyHash;

	// 앱 시작 시 자동으로 더미 해시 생성
	@PostConstruct
	void initDummyHash() {
		dummyHash = passwordEncoder.encode("dummy-password-for-timing");
	}

	// 셀러 회원가입: 중복 확인 -> 비밀번호 암호화 -> 승인 대기(PENDING)로 저장
	@Transactional
	public SellerSignupResponse signup(SellerSignupRequest request) {
		if (sellerRepository.existsByLoginId(request.getLoginId())) {
			throw new BusinessException(SellerErrorCode.DUPLICATE_LOGIN_ID);
		}
		if (sellerRepository.existsByEmail(request.getEmail())) {
			throw new BusinessException(SellerErrorCode.DUPLICATE_EMAIL);
		}
		if (sellerRepository.existsByBusinessNumber(request.getBusinessNumber())) {
			throw new BusinessException(SellerErrorCode.DUPLICATE_BUSINESS_NUMBER);
		}

		String encodedPassword = passwordEncoder.encode(request.getPassword());
		Seller seller = Seller.create(request.getLoginId(), encodedPassword, request.getEmail(),
			request.getBusinessNumber(), request.getOwnerName(), request.getOwnerPhone(), request.getBusinessAddress());

		return SellerSignupResponse.from(sellerRepository.save(seller));
	}

	// 셀러 로그인
	public SellerLoginResponse login(SellerLoginRequest request) {

		// +) 로그인 횟수 count
		loginAttemptRepository.validateAttempt(LoginAttemptPolicy.SELLER, request.getLoginId());

		// 1. 해당하는 id가 있는지 확인 -> 없으면 에러
		Seller seller = sellerRepository.findByLoginId(request.getLoginId())
			.orElse(null);
		if (seller == null) {
			// id가 없어도 비밀번호 비교를 수행해 응답 시간을 맞춤 (응답 시간 차이로 id 존재여부가 드러나는 것 방지)
			passwordEncoder.matches(request.getPassword(), dummyHash);
			throw new BusinessException(AuthErrorCode.INVALID_CREDENTIALS);
		}

		// 2. id o -> password 확인
		if (!passwordEncoder.matches(request.getPassword(), seller.getPassword())) {
			throw new BusinessException(AuthErrorCode.INVALID_CREDENTIALS);
		}

		// +) 로그인 성공 시 횟수 0으로 초기화
		loginAttemptRepository.remove(LoginAttemptPolicy.SELLER, request.getLoginId());

		// 3. password 일치 -> 승인된 셀러인지 확인 (승인 대기, 반려, 정지 상태는 로그인 불가)
		if (seller.getStatus() != SellerStatus.APPROVED) {
			throw new BusinessException(SellerErrorCode.INACTIVE_SELLER);
		}

		// 4. 승인 상태 -> 토큰 발급
		String accessToken = jwtUtil.createAccessToken(seller.getId(), UserRole.SELLER);
		String refreshToken = jwtUtil.createRefreshToken(seller.getId(), UserRole.SELLER);

		// 5. refresh token redis 저장
		refreshTokenRepository.save(UserRole.SELLER, seller.getId(), refreshToken);

		// 6. 반환
		return SellerLoginResponse.from(seller, accessToken, refreshToken);
	}

	// 셀러 로그아웃 (정지된 셀러도 로그아웃할 수 있도록 상태는 확인하지 않음)
	public void logout(SellerLogoutRequest request) {

		// 1. 토큰 검증 및 userId 반환
		Long sellerId = refreshTokenValidator.validateToken(request.getRefreshToken(), UserRole.SELLER);

		// 2. 셀러 id가 존재하는지
		Seller seller = sellerRepository.findById(sellerId)
			.orElseThrow(() -> new BusinessException(SellerErrorCode.SELLER_NOT_FOUND));

		// 3. redis에 저장된 토큰값과 비교
		refreshTokenValidator.validateStoredToken(request.getRefreshToken(), UserRole.SELLER, sellerId);

		// 4. redis refresh token 제거
		refreshTokenRepository.remove(UserRole.SELLER, seller.getId());
	}

	// 셀러 토큰 재발급
	public SellerReissueResponse reissue(SellerReissueRequest request) {

		// 1. 토큰 검증 및 userId 반환
		Long sellerId = refreshTokenValidator.validateToken(request.getRefreshToken(), UserRole.SELLER);

		// 2. seller 존재 하는지
		Seller seller = sellerRepository.findById(sellerId)
			.orElseThrow(() -> new BusinessException(SellerErrorCode.SELLER_NOT_FOUND));

		// 3. 승인된 셀러인지 확인 (승인 대기, 반려, 정지 상태는 재발급 불가)
		if (seller.getStatus() != SellerStatus.APPROVED) {
			throw new BusinessException(SellerErrorCode.INACTIVE_SELLER);
		}

		// 4. redis token 값 비교
		refreshTokenValidator.validateStoredToken(request.getRefreshToken(), UserRole.SELLER, seller.getId());

		// 5. 토큰 재발급 후 refresh token redis 저장
		String newAccessToken = jwtUtil.createAccessToken(sellerId, UserRole.SELLER);
		String newRefreshToken = jwtUtil.createRefreshToken(sellerId, UserRole.SELLER);

		refreshTokenRepository.save(UserRole.SELLER, sellerId, newRefreshToken);

		// 6. dto 반환
		return SellerReissueResponse.from(newAccessToken, newRefreshToken);
	}

	// 비밀번호 찾기 (본인 확인): 사업자번호, 아이디, 대표자 연락처가 모두 맞으면 재설정 토큰 발급
	public SellerPasswordVerifyResponse verifyPassword(SellerPasswordVerifyRequest request) {

		// 1. 세 값이 모두 일치하는 셀러 찾기 (어느 값이 틀렸는지는 알려주지 않는다)
		Seller seller = sellerRepository.findByLoginId(request.getLoginId())
			.filter(found -> found.getBusinessNumber().equals(request.getBusinessNumber()))
			.filter(found -> found.getOwnerPhone().equals(request.getOwnerPhone()))
			.orElseThrow(() -> new BusinessException(SellerErrorCode.SELLER_NOT_FOUND));

		// 2. 추측할 수 없는 랜덤 토큰을 만들어 Redis에 10분 저장
		String resetToken = UUID.randomUUID().toString();
		sellerPasswordResetTokenRepository.save(resetToken, seller.getId());

		return SellerPasswordVerifyResponse.of(resetToken,
			SellerPasswordResetTokenRepository.TOKEN_TTL.toSeconds());
	}

	// 비밀번호 변경: 재설정 토큰 확인 -> 새 비밀번호 암호화 저장 -> 로그인 토큰 삭제
	@Transactional
	public void updatePassword(SellerPasswordUpdateRequest request) {

		// 1. 토큰으로 셀러 id 꺼내기 (꺼내면서 바로 지워서 한 번만 쓸 수 있다)
		Long sellerId = sellerPasswordResetTokenRepository.consume(request.getResetToken())
			.orElseThrow(() -> new BusinessException(SellerErrorCode.INVALID_RESET_TOKEN));

		// 2. 셀러 행을 잠그고 읽은 뒤 새 비밀번호 암호화 후 변경
		// (잠그지 않으면 동시에 커밋된 관리자 정지를 읽기 전 상태로 덮어쓸 수 있다)
		Seller seller = sellerRepository.findByIdForUpdate(sellerId)
			.orElseThrow(() -> new BusinessException(SellerErrorCode.SELLER_NOT_FOUND));
		seller.updatePassword(passwordEncoder.encode(request.getNewPassword()));

		// 3. 예전 비밀번호로 받은 refresh token을 지워서 다시 로그인하게 한다
		refreshTokenRepository.remove(UserRole.SELLER, sellerId);
	}
}
