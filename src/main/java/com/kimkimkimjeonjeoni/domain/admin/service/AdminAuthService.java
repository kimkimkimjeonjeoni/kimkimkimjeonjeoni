package com.kimkimkimjeonjeoni.domain.admin.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AdminErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AuthErrorCode;
import com.kimkimkimjeonjeoni.common.security.LoginAttemptPolicy;
import com.kimkimkimjeonjeoni.common.security.LoginAttemptRepository;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.common.security.jwt.RefreshTokenRepository;
import com.kimkimkimjeonjeoni.common.security.jwt.RefreshTokenValidator;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminLoginRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminLogoutRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminTokenReissueRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminLoginResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminTokenReissueResponse;
import com.kimkimkimjeonjeoni.domain.admin.entity.Admin;
import com.kimkimkimjeonjeoni.domain.admin.enums.AdminStatus;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminAuthService {

	// 속성
	private final AdminRepository adminRepository;
	private final RefreshTokenRepository refreshTokenRepository;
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

	// 기능
	public AdminLoginResponse login(AdminLoginRequest request) {

		// +) 로그인 횟수 count
		loginAttemptRepository.validateAttempt(LoginAttemptPolicy.ADMIN, request.getLoginId());

		// 1. 해당하는 id가 있는지 확인 -> 없으면 에러
		Admin admin = adminRepository.findByLoginId(request.getLoginId())
			.orElse(null);
		if (admin == null) {
			// id가 없어도 비밀번호 비교를 수행해 응답 시간을 맞춤 (응답 시간 차이로 id 존재여부가 드러나는 것 방지)
			passwordEncoder.matches(request.getPassword(), dummyHash);
			throw new BusinessException(AuthErrorCode.INVALID_CREDENTIALS);
		}

		// 2. id o -> password 확인
		if (!passwordEncoder.matches(request.getPassword(), admin.getPassword())) {
			throw new BusinessException(AuthErrorCode.INVALID_CREDENTIALS);
		}

		// +) 로그인에 성공하면 실패횟수를 0으로 되돌린다.
		loginAttemptRepository.remove(LoginAttemptPolicy.ADMIN, request.getLoginId());

		// 3. password 일치 -> 상태 확인
		if (admin.getStatus() != AdminStatus.ACTIVE) {
			throw new BusinessException(AdminErrorCode.INACTIVE_ADMIN);
		}

		// 4. 활성 상태 -> 토큰 발급
		String accessToken = jwtUtil.createAdminAccessToken(admin.getId(), admin.getRole());
		String refreshToken = jwtUtil.createAdminRefreshToken(admin.getId());

		// 5. refresh token redis 저장
		refreshTokenRepository.save(UserRole.ADMIN, admin.getId(), refreshToken);

		// 6. 로그인 응답
		AdminLoginResponse response = AdminLoginResponse.of(admin, accessToken, refreshToken);

		// 7. 반환
		return response;

	}

	// 관리자 토큰 재발급
	public AdminTokenReissueResponse reissueToken(AdminTokenReissueRequest request) {

		// 1. 토큰 검증 및 userId 반환
		Long adminId = refreshTokenValidator.validateToken(request.getRefreshToken(), UserRole.ADMIN);

		// 2. 관리자 id가 존재하는지
		Admin admin = adminRepository.findById(adminId)
			.orElseThrow(() -> new BusinessException(AdminErrorCode.ADMIN_NOT_FOUND));

		// 3. 비활성인지 아닌지
		if (admin.getStatus().equals(AdminStatus.INACTIVE)) {
			throw new BusinessException(AdminErrorCode.INACTIVE_ADMIN);
		}

		// 4. redis에 저장된 토큰값과 비교
		refreshTokenValidator.validateStoredToken(request.getRefreshToken(), UserRole.ADMIN, adminId);

		// 5. 새로 발급하고 redis 값 저장하기
		String newAccessToken = jwtUtil.createAdminAccessToken(admin.getId(), admin.getRole());
		String newRefreshToken = jwtUtil.createAdminRefreshToken(admin.getId());

		refreshTokenRepository.save(UserRole.ADMIN, admin.getId(), newRefreshToken);

		// 6. 반환
		AdminTokenReissueResponse response = AdminTokenReissueResponse.from(newAccessToken, newRefreshToken);

		return response;
	}

	// 관리자 로그아웃
	public void logout(AdminLogoutRequest request) {

		// 1. 토큰 검증 및 userId 반환
		Long adminId = refreshTokenValidator.validateToken(request.getRefreshToken(), UserRole.ADMIN);

		// 2. 관리자 id가 존재하는지
		Admin admin = adminRepository.findById(adminId)
			.orElseThrow(() -> new BusinessException(AdminErrorCode.ADMIN_NOT_FOUND));

		// 3. 비활성인지 아닌지
		if (admin.getStatus().equals(AdminStatus.INACTIVE)) {
			throw new BusinessException(AdminErrorCode.INACTIVE_ADMIN);
		}

		// 4. redis에 저장된 토큰값과 비교
		refreshTokenValidator.validateStoredToken(request.getRefreshToken(), UserRole.ADMIN, adminId);

		// 5. redis refresh token 제거
		refreshTokenRepository.remove(UserRole.ADMIN, admin.getId());

	}
}
