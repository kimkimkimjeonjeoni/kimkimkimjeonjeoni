package com.kimkimkimjeonjeoni.domain.admin.service;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.event.AdminDeactivatedEvent;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AdminErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CustomerErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.common.security.jwt.RefreshTokenRepository;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminCreateRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminCustomerStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminPasswordResetRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminPasswordUpdateRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminRoleUpdateRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminCreateResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminCustomerGetResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminCustomerListGetResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminCustomerStatusUpdateResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminGetListResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminGetResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminRoleUpdateResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminStatusUpdateResponse;
import com.kimkimkimjeonjeoni.domain.admin.entity.Admin;
import com.kimkimkimjeonjeoni.domain.admin.enums.AdminStatus;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.enums.CustomerStatus;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminService {

	private final AdminRepository adminRepository;
	private final CustomerRepository customerRepository;
	private final RefreshTokenRepository refreshTokenRepository;
	private final PasswordEncoder passwordEncoder;
	private final ApplicationEventPublisher eventPublisher;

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
	public void resetPassword(AuthUser authUser, Long adminId, AdminPasswordResetRequest request) {

		// 1. 슈퍼 관리자 본인은 비밀번호 초기화 불가
		if (authUser.getId().equals(adminId)) {
			throw new BusinessException(AdminErrorCode.CANNOT_RESET_OWN_PASSWORD);
		}

		// 2. 존재하는 adminId인지, x -> 에러
		Admin admin = findAdminById(adminId);
		validateNotRoot(admin);

		// 3. 비밀번호 암호화
		String encodedPassword = passwordEncoder.encode(request.getNewPassword());

		// 4. 엔티티에 바뀐 비밀번호 저장
		admin.updatePassword(encodedPassword);

		// 5. redis refresh token 삭제
		refreshTokenRepository.remove(UserRole.ADMIN, admin.getId());
	}

	// 본인 조회
	public AdminGetResponse findAdmin(AuthUser authUser) {

		// 1. 존재하고 활성 상태인 관리자인지, x -> 에러
		Admin admin = findActiveAdminById(authUser.getId());

		// 2. dto 반환
		AdminGetResponse response = AdminGetResponse.from(admin);

		return response;

	}

	// 관리자 목록 조회
	public PageResponse<AdminGetListResponse> findAdminList(AdminStatus status, Sort.Direction direction, int page) {

		// 1. 생성일 기준 정렬
		Pageable pageable = PageRequest.of(page, 20, Sort.by(direction, "createdAt", "id"));

		// 2. status o -> 해당 상태만 조회, status x -> 전체 조회
		Page<Admin> adminPage = status == null
			? adminRepository.findAll(pageable)
			: adminRepository.findAllByStatus(status, pageable);

		// 3. dto 변환
		Page<AdminGetListResponse> responsePage = adminPage.map(admin -> AdminGetListResponse.from(admin));

		// 4. 공통 페이지 응답으로 감싸기
		PageResponse<AdminGetListResponse> response = PageResponse.from(responsePage);

		return response;
	}

	// 관리자 권한 변경
	@Transactional
	public AdminRoleUpdateResponse updateRole(AuthUser authUser, Long adminId, AdminRoleUpdateRequest request) {

		// 1. 관리자 본인 권한 변경 불가
		if (authUser.getId().equals(adminId)) {
			throw new BusinessException(AdminErrorCode.CANNOT_UPDATE_OWN_ROLE);
		}

		// 2. 존재하는 adminId 인지
		Admin admin = findAdminById(adminId);
		validateNotRoot(admin);

		// 3. admin의 role == 요청받은 role -> 불필요한 로그 쌓는 걸 방지하기 위함
		if (admin.getRole().equals(request.getRole())) {
			throw new BusinessException(AdminErrorCode.SAME_AS_CURRENT_ROLE);
		}

		// 4. admin role 값 변경 및 저장
		admin.updateRole(request.getRole());

		// 5. redis refresh token 삭제
		refreshTokenRepository.remove(UserRole.ADMIN, admin.getId());

		// 6. dto 변환
		AdminRoleUpdateResponse response = AdminRoleUpdateResponse.from(admin);

		return response;
	}

	// 관리자 활성/ 비활성
	@Transactional
	public AdminStatusUpdateResponse updateStatus(AuthUser authUser, Long adminId, AdminStatusUpdateRequest request) {

		// 1. 슈퍼관리자 본인 상태는 변경 불가
		if (authUser.getId().equals(adminId)) {
			throw new BusinessException(AdminErrorCode.CANNOT_UPDATE_OWN_STATUS);
		}

		// 2. 존재하는 adminId 인지
		Admin admin = findAdminById(adminId);
		validateNotRoot(admin);

		// 3.admin의 상태와 요청받은 상태가 같으면 변경 불가 -> 불필요한 로그 쌓지 않기 위함
		if (admin.getStatus().equals(request.getStatus())) {
			throw new BusinessException(AdminErrorCode.SAME_AS_CURRENT_STATUS);
		}

		// 4. 상태 변경 후 저장
		admin.updateStatus(request.getStatus());

		// 5. redis refresh token 삭제
		refreshTokenRepository.remove(UserRole.ADMIN, admin.getId());

		// 6. dto 변환
		AdminStatusUpdateResponse response = AdminStatusUpdateResponse.from(admin);

		// 7. 비활성화 시 이벤트 발행
		if (admin.getStatus() != AdminStatus.ACTIVE) {
			eventPublisher.publishEvent(AdminDeactivatedEvent.from(admin.getId()));
		}

		return response;
	}

	// 관리자 본인 비밀번호 변경
	@Transactional
	public void updatePassword(AuthUser authUser, AdminPasswordUpdateRequest request) {

		// 1. 존재하고 활성 상태인 관리자인지, x -> 에러
		Admin admin = findActiveAdminById(authUser.getId());

		// 2. 기존 비밀번호랑 일치하는지 확인
		if (!passwordEncoder.matches(request.getCurrentPassword(), admin.getPassword())) {
			throw new BusinessException(AdminErrorCode.INVALID_CURRENT_PASSWORD);
		}

		// 3. 현재 비밀번호와 새 비밀번호가 같으면 변경 불가
		if (request.getCurrentPassword().equals(request.getNewPassword())) {
			throw new BusinessException(AdminErrorCode.SAME_AS_CURRENT_PASSWORD);
		}

		// 4. 비밀번호 암호화
		String password = passwordEncoder.encode(request.getNewPassword());

		// 5. 새로운 비밀번호 저장
		admin.updatePassword(password);

		// 6. redis refresh token 삭제
		refreshTokenRepository.remove(UserRole.ADMIN, admin.getId());

	}

	// 관리자 회원 상세 조회 (탈퇴한 회원도 조회 가능)
	public AdminCustomerGetResponse findCustomer(Long customerId) {

		// 1. 존재하는 회원 id 인지
		Customer customer = customerRepository.findById(customerId)
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));

		AdminCustomerGetResponse response = AdminCustomerGetResponse.from(customer);

		return response;
	}

	// 관리자 회원 목록 조회 및 검색
	public PageResponse<AdminCustomerListGetResponse> findCustomerList(String keyword, GradeName grade,
		Sort.Direction direction, int page) {

		// 1. page 설정 (정렬은 repository에서 처리)
		Pageable pageable = PageRequest.of(page, 20);

		// 2. 조건에 맞는 회원 조회
		Page<Customer> customerPage = customerRepository.findCustomerList(keyword, grade, direction, pageable);

		// 3. dto 변환
		Page<AdminCustomerListGetResponse> responsePage = customerPage
			.map(customer -> AdminCustomerListGetResponse.from(customer));

		// 4. 공통 페이지 응답으로 감쌈
		PageResponse<AdminCustomerListGetResponse> response = PageResponse.from(responsePage);

		return response;
	}

	// 관리자 회원 상태 변경
	@Transactional
	public AdminCustomerStatusUpdateResponse updateCustomerStatus(Long customerId,
		AdminCustomerStatusUpdateRequest request) {

		// 1. customerid가 존재하는지
		Customer customer = customerRepository.findById(customerId)
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));

		// 2. customer status == request의 status 같으면 에러
		if (customer.getStatus() == request.getStatus()) {
			throw new BusinessException(CustomerErrorCode.SAME_AS_CURRENT_STATUS);
		}

		// 3. 변경 및 저장
		customer.updateStatus(request.getStatus());

		// + 정지할 경우 Refresh token redis에서 삭제
		if (request.getStatus() == CustomerStatus.SUSPENDED) {
			refreshTokenRepository.remove(UserRole.CUSTOMER, customerId);
		}

		// 4. dto 변환
		AdminCustomerStatusUpdateResponse response = AdminCustomerStatusUpdateResponse.from(customer);

		return response;
	}

	// 관리자 단건 조회, 없으면 에러
	private Admin findAdminById(Long adminId) {
		return adminRepository.findById(adminId)
			.orElseThrow(() -> new BusinessException(AdminErrorCode.ADMIN_NOT_FOUND));
	}

	// 활성 관리자 단건 조회, 비활성이면 에러 -> 비활성화 전에 발급된 토큰으로 본인 API를 쓰는 걸 막기 위함
	private Admin findActiveAdminById(Long adminId) {
		Admin admin = findAdminById(adminId);

		if (admin.getStatus() != AdminStatus.ACTIVE) {
			throw new BusinessException(AdminErrorCode.INACTIVE_ADMIN);
		}

		return admin;
	}

	// 최고 관리자(id=1)는 다른 관리자가 권한, 상태, 비밀번호를 변경할 수 없음
	private void validateNotRoot(Admin admin) {
		if (admin.isRoot()) {
			throw new BusinessException(AdminErrorCode.CANNOT_UPDATE_ROOT_ADMIN);
		}
	}
}
