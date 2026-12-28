package com.kimkimkimjeonjeoni.domain.adminlog.service;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.admin.entity.Admin;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;
import com.kimkimkimjeonjeoni.domain.adminlog.dto.response.AdminLogListResponse;
import com.kimkimkimjeonjeoni.domain.adminlog.entity.AdminLog;
import com.kimkimkimjeonjeoni.domain.adminlog.enums.AdminLogActorRole;
import com.kimkimkimjeonjeoni.domain.adminlog.repository.AdminLogRepository;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminLogService {

	private final AdminLogRepository adminLogRepository;
	private final AdminRepository adminRepository;
	private final SellerRepository sellerRepository;

	// 관리자 로그 저장
	// 업무 트랜잭션이 롤백돼도 실패 기록은 남도록 새 트랜잭션에서 저장하고,
	// 로그 저장이 실패해도 원래 요청의 응답에는 영향을 주지 않는다
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void save(AdminLogRecord record) {
		try {
			AuthUser actor = record.actor();
			if (actor == null || !isLoggableRole(actor.getUserRole())) {
				return;
			}
			AdminLogActorRole actorRole = actor.getUserRole() == UserRole.ADMIN
				? AdminLogActorRole.ADMIN : AdminLogActorRole.SELLER;
			adminLogRepository.save(AdminLog.create(actor.getId(), findActorName(actor), actorRole, record.action(),
				record.targetType(), record.targetId(), null, record.httpMethod(), record.requestUri(), record.ip(),
				record.success(), record.errorMessage()));
		} catch (RuntimeException exception) {
			log.warn("관리자 로그 저장 실패: action={}", record.action(), exception);
		}
	}

	// 관리자 로그 목록 (조건은 모두 선택, 최신순)
	public PageResponse<AdminLogListResponse> findAdminLogList(String action, AdminLogActorRole actorRole,
		Long actorId, LocalDate from, LocalDate to, Pageable pageable) {
		LocalDateTime start = from == null ? null : from.atStartOfDay();
		LocalDateTime end = to == null ? null : to.plusDays(1).atStartOfDay();
		return PageResponse.from(adminLogRepository.search(action, actorRole, actorId, start, end, pageable),
			AdminLogListResponse::from);
	}

	private boolean isLoggableRole(UserRole role) {
		return role == UserRole.ADMIN || role == UserRole.SELLER;
	}

	// 기록 당시 로그인 ID를 남긴다
	private String findActorName(AuthUser actor) {
		if (actor.getUserRole() == UserRole.ADMIN) {
			return adminRepository.findById(actor.getId()).map(Admin::getLoginId).orElse("unknown");
		}
		return sellerRepository.findById(actor.getId()).map(Seller::getLoginId).orElse("unknown");
	}

	// Aspect가 모은 요청 정보
	public record AdminLogRecord(AuthUser actor, String action, String targetType, Long targetId, String httpMethod,
		String requestUri, String ip, boolean success, String errorMessage) {
	}
}
