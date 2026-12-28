package com.kimkimkimjeonjeoni.domain.adminlog.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.adminlog.annotation.AdminLog;
import com.kimkimkimjeonjeoni.domain.adminlog.service.AdminLogService;
import com.kimkimkimjeonjeoni.domain.adminlog.service.AdminLogService.AdminLogRecord;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// @AdminLog가 붙은 메서드가 끝나면 성공·실패와 상관없이 관리자 로그를 남긴다
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AdminLogAspect {

	private final AdminLogService adminLogService;

	@Around("@annotation(adminLog)")
	public Object record(ProceedingJoinPoint joinPoint, AdminLog adminLog) throws Throwable {
		Long targetId = findTargetIdFromParam(joinPoint, adminLog.targetIdParam());
		Object result;
		try {
			result = joinPoint.proceed();
		} catch (Throwable exception) {
			// 업무가 실패한 경우: 실패 로그를 남기고 원래 예외를 그대로 던진다
			saveSafely(adminLog, targetId, false, toErrorMessage(exception));
			throw exception;
		}
		// 업무가 성공한 경우: 로그 저장이 실패해도 성공 응답은 그대로 돌려준다
		saveSafely(adminLog, targetId == null ? findTargetIdFromResponse(result, adminLog.targetIdField()) : targetId,
			true, null);
		return result;
	}

	// 로그 저장(트랜잭션 시작·커밋 포함)에서 난 예외는 여기서 막아서 업무 결과와 섞이지 않게 한다
	private void saveSafely(AdminLog adminLog, Long targetId, boolean success, String errorMessage) {
		try {
			HttpServletRequest request = currentRequest();
			adminLogService.save(new AdminLogRecord(currentUser(), adminLog.action(),
				blankToNull(adminLog.targetType()), targetId, request == null ? null : request.getMethod(),
				request == null ? null : request.getRequestURI(), request == null ? null : request.getRemoteAddr(),
				success, errorMessage));
		} catch (RuntimeException exception) {
			log.warn("관리자 로그 저장 실패: action={}", adminLog.action(), exception);
		}
	}

	private Long findTargetIdFromParam(ProceedingJoinPoint joinPoint, String paramName) {
		if (paramName.isBlank()) {
			return null;
		}
		String[] names = ((MethodSignature)joinPoint.getSignature()).getParameterNames();
		Object[] args = joinPoint.getArgs();
		for (int i = 0; i < names.length; i++) {
			if (names[i].equals(paramName) && args[i] instanceof Long id) {
				return id;
			}
		}
		return null;
	}

	private Long findTargetIdFromResponse(Object result, String fieldName) {
		if (fieldName.isBlank() || !(result instanceof ResponseEntity<?> entity)
			|| !(entity.getBody() instanceof ApiResponse<?> body) || body.getData() == null) {
			return null;
		}
		BeanWrapperImpl data = new BeanWrapperImpl(body.getData());
		if (data.isReadableProperty(fieldName) && data.getPropertyValue(fieldName) instanceof Long id) {
			return id;
		}
		return null;
	}

	private AuthUser currentUser() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof AuthUser authUser) {
			return authUser;
		}
		return null;
	}

	private HttpServletRequest currentRequest() {
		if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
			return attributes.getRequest();
		}
		return null;
	}

	private String toErrorMessage(Throwable exception) {
		if (exception instanceof BusinessException businessException) {
			return businessException.getErrorCode().getCode() + " " + businessException.getMessage();
		}
		return exception.getClass().getSimpleName();
	}

	private String blankToNull(String value) {
		return value.isBlank() ? null : value;
	}
}
