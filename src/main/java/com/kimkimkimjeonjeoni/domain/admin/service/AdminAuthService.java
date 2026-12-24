package com.kimkimkimjeonjeoni.domain.admin.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AdminErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AuthErrorCode;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.common.security.jwt.RefreshTokenRepository;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminLoginRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminLoginResponse;
import com.kimkimkimjeonjeoni.domain.admin.entity.Admin;
import com.kimkimkimjeonjeoni.domain.admin.enums.AdminStatus;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AdminAuthService {

	// 속성
	private final AdminRepository adminRepository;
	private final RefreshTokenRepository refreshTokenRepository;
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

		// 3. password 일치 -> 상태 확인
		if (admin.getStatus() != AdminStatus.ACTIVE) {
			throw new BusinessException(AdminErrorCode.INACTIVE_ADMIN);
		}

		// 4. 활성 상태 -> 토큰 발급
		String accessToken = jwtUtil.createAdminAccessToken(admin.getId(), admin.getRole());
		String refreshToken = jwtUtil.createRefreshToken(admin.getId(), UserRole.ADMIN);

		// 5. refresh token redis 저장
		refreshTokenRepository.save(UserRole.ADMIN, admin.getId(), refreshToken);

		// 6. 로그인 응답
		AdminLoginResponse response = AdminLoginResponse.of(admin, accessToken, refreshToken);

		// 7. 반환
		return response;

	}
}
