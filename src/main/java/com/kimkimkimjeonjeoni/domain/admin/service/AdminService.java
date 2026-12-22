package com.kimkimkimjeonjeoni.domain.admin.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AdminErrorCode;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminCreateRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminPasswordResetRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminCreateResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminGetResponse;
import com.kimkimkimjeonjeoni.domain.admin.entity.Admin;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminService {

	private final AdminRepository adminRepository;
	private final PasswordEncoder passwordEncoder;

	// 관리자 계정 생성 (super)
	@Transactional
	public AdminCreateResponse createAdmin(AdminCreateRequest request) {

		// 1. 존재하는 loginId 인지 검증, o -> 에러
		if (adminRepository.existsByLoginId(request.getLoginId())) {
			throw new BusinessException(AdminErrorCode.DUPLICATE_LOGIN_ID);
		}

		// 2. 비밀번호 암호화
		String encodedPassword = passwordEncoder.encode(request.getPassword());

		// 3. 엔티티 저장
		Admin admin = Admin.create(request.getLoginId(), encodedPassword, request.getName(), request.getEmail(),
			request.getPhone(), request.getAdminRole());

		Admin saveAdmin = adminRepository.save(admin);

		// 4. dto 반환
		AdminCreateResponse response = AdminCreateResponse.from(saveAdmin);

		return response;
	}

	// 관리자 비밀번호 초기화
	@Transactional
	public void resetPassword(Long adminId, AdminPasswordResetRequest request) {

		// 1. 존재하는 adminId인지, x -> 에러
		Admin admin = adminRepository.findById(adminId)
			.orElseThrow(() -> new BusinessException(AdminErrorCode.ADMIN_NOT_FOUND));

		// 2. 비밀번호 암호화
		String encodedPassword = passwordEncoder.encode(request.getNewPassword());

		// 3. 엔티티에 바뀐 비밀번호 저장
		admin.updatePassword(encodedPassword);
	}

	// 본인 조회
	public AdminGetResponse findAdmin(AuthUser authUser) {

		// 1. 존재하는 adminId인지, x -> 에러
		Admin admin = adminRepository.findById(authUser.getId())
			.orElseThrow(() -> new BusinessException(AdminErrorCode.ADMIN_NOT_FOUND));

		// 2. dto 반환
		AdminGetResponse response = AdminGetResponse.from(admin);

		return response;

	}
}
