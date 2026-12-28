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

// @AdminLog가 붙은 메서드가 끝나면 성공·실패와 상관없이 관리자 로그를 남긴다
@Aspect
@Component
@RequiredArgsConstructor
public class AdminLogAspect {

	private final AdminLogService adminLogService;

	@Around("@annotation(adminLog)")
	public Object record(ProceedingJoinPoint joinPoint, AdminLog adminLog) throws Throwable {
		Long targetId = findTargetIdFromParam(joinPoint, adminLog.targetIdParam());
		try {
			Object result = joinPoint.proceed();
			if (targetId == null) {
				targetId = findTargetIdFromResponse(result, adminLog.targetIdField());
			}
			save(adminLog, targetId, true, null);
			return result;
		} catch (Throwable exception) {
			save(adminLog, targetId, false, toErrorMessage(exception));
			throw exception;
		}
	}

	private void save(AdminLog adminLog, Long targetId, boolean success, String errorMessage) {
		HttpServletRequest request = currentRequest();
		adminLogService.save(new AdminLogRecord(currentUser(), adminLog.action(), blankToNull(adminLog.targetType()),
			targetId, request == null ? null : request.getMethod(), request == null ? null : request.getRequestURI(),
			request == null ? null : clientIp(request), success, errorMessage));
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

	// 프록시(로드밸런서)를 거치면 실제 클라이언트 IP는 X-Forwarded-For의 첫 번째 값이다
	private String clientIp(HttpServletRequest request) {
		String forwardedFor = request.getHeader("X-Forwarded-For");
		if (forwardedFor != null && !forwardedFor.isBlank()) {
			return forwardedFor.split(",")[0].trim();
		}
		return request.getRemoteAddr();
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
