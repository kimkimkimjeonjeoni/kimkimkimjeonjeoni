package com.kimkimkimjeonjeoni.common.exception;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.kimkimkimjeonjeoni.common.exception.errorcode.AuthErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CommonErrorCode;
import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.ApiResponse.ValidationError;

import lombok.extern.slf4j.Slf4j;

/**
 * 전역 예외 처리.
 *
 * <p>Spring MVC 표준 예외(잘못된 JSON, 타입 불일치, 파라미터 누락, 404, 405, 415 등)는
 * <br>ResponseEntityExceptionHandler가 올바른 상태 코드로 잡아주고,
 * <br>여기서는 handleExceptionInternal에서 응답 형식만 ApiResponse로 바꾼다.
 *
 * <p>도메인 에러는 핸들러를 추가하지 말고,
 * <br>도메인별 ErrorCode enum을 만들어 BusinessException으로 던진다.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	// 서비스 코드에서 직접 던지는 도메인 예외
	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException ex) {
		ErrorCode errorCode = ex.getErrorCode();
		if (errorCode.getStatus() >= 500) {
			log.error("BusinessException: {} - {}", errorCode.getCode(), errorCode.getMessage(), ex);
		} else {
			log.warn("BusinessException: {} - {}", errorCode.getCode(), errorCode.getMessage());
		}
		return toResponse(errorCode, null);
	}

	// @Secured, @PreAuthorize 권한 부족 (없으면 맨 아래 Exception 핸들러에 걸려 500이 된다)
	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
		log.warn("Access denied: {}", ex.getMessage());
		return toResponse(AuthErrorCode.FORBIDDEN, null);
	}

	// DB 제약 조건 위반 (unique 중복, NOT NULL, FK 등): 동시 요청으로 사전 검사(exists)를 통과한 경우를 대비해 409로 응답한다
	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ApiResponse<Void>> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
		log.warn("Data integrity violation: {}", ex.getMostSpecificCause().getMessage());
		return toResponse(CommonErrorCode.DATA_CONFLICT, null);
	}

	// 락 대기 시간 초과, 데드락: 다시 시도하면 성공할 수 있는 요청이므로 500 대신 409로 응답한다
	@ExceptionHandler(PessimisticLockingFailureException.class)
	public ResponseEntity<ApiResponse<Void>> handleLockFailure(PessimisticLockingFailureException ex) {
		log.warn("Lock not acquired: {}", ex.getMostSpecificCause().getMessage());
		return toResponse(CommonErrorCode.LOCK_NOT_ACQUIRED, null);
	}

	// 목록 조회에서 없는 필드로 정렬한 경우(?sort=없는필드): 클라이언트의 잘못된 요청이므로 400으로 응답한다
	@ExceptionHandler(PropertyReferenceException.class)
	public ResponseEntity<ApiResponse<Void>> handlePropertyReference(PropertyReferenceException ex) {
		log.warn("Invalid sort property: {}", ex.getMessage());
		return toResponse(CommonErrorCode.INVALID_INPUT, null);
	}

	// @Valid @RequestBody 검증 실패: 어떤 필드가 왜 틀렸는지 validationErrors에 담는다
	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
		HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<ValidationError> errors = ex.getBindingResult().getFieldErrors().stream()
			.map(fieldError -> ValidationError.of(fieldError.getField(), fieldError.getDefaultMessage()))
			.toList();
		log.warn("Validation failed: {}", errors);
		return toObjectResponse(CommonErrorCode.INVALID_INPUT, errors, headers);
	}

	// @PathVariable, @RequestParam 등에 붙인 제약 조건(@Min, @NotBlank 등) 검증 실패
	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
		HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<ValidationError> errors = ex.getParameterValidationResults().stream()
			.flatMap(result -> result.getResolvableErrors().stream()
				.map(error -> ValidationError.of(
					result.getMethodParameter().getParameterName(), error.getDefaultMessage())))
			.toList();
		log.warn("Method validation failed: {}", errors);
		return toObjectResponse(CommonErrorCode.INVALID_INPUT, errors, headers);
	}

	// 나머지 Spring MVC 표준 예외를 상태 코드에 맞는 ErrorCode로 바꾼다
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
		HttpStatusCode statusCode, WebRequest request) {
		if (request instanceof ServletWebRequest servletWebRequest
			&& servletWebRequest.getResponse() != null
			&& servletWebRequest.getResponse().isCommitted()) {
			return null;
		}

		if (statusCode.is5xxServerError()) {
			log.error("Spring MVC exception", ex);
		} else {
			log.warn("Spring MVC exception: {}", ex.getMessage());
		}
		return toObjectResponse(toErrorCode(statusCode), null, headers);
	}

	// 위에서 처리하지 못한 모든 예외: 상세 내용은 로그에만 남기고 클라이언트에는 숨긴다
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Void>> handleUnexpectedException(Exception ex) {
		log.error("Unhandled exception", ex);
		return toResponse(CommonErrorCode.INTERNAL_SERVER_ERROR, null);
	}

	// Spring MVC가 정한 상태 코드를 그대로 지키도록 상태별 ErrorCode를 고른다
	// (목록에 없는 상태는 400/500으로 바뀌므로, 직접 던지는 에러는 ResponseStatusException 대신 BusinessException을 쓴다)
	private ErrorCode toErrorCode(HttpStatusCode statusCode) {
		return switch (statusCode.value()) {
			case 400 -> CommonErrorCode.INVALID_INPUT;
			case 401 -> AuthErrorCode.UNAUTHORIZED;
			case 403 -> AuthErrorCode.FORBIDDEN;
			case 404 -> CommonErrorCode.NOT_FOUND;
			case 405 -> CommonErrorCode.METHOD_NOT_ALLOWED;
			case 406 -> CommonErrorCode.NOT_ACCEPTABLE;
			case 409 -> CommonErrorCode.DATA_CONFLICT;
			case 413 -> CommonErrorCode.PAYLOAD_TOO_LARGE;
			case 415 -> CommonErrorCode.UNSUPPORTED_MEDIA_TYPE;
			default -> {
				log.warn("매핑되지 않은 HTTP 상태 {}를 {}로 바꿔 응답합니다.", statusCode.value(),
					statusCode.is4xxClientError() ? 400 : 500);
				yield statusCode.is4xxClientError()
					? CommonErrorCode.INVALID_INPUT
					: CommonErrorCode.INTERNAL_SERVER_ERROR;
			}
		};
	}

	private ResponseEntity<ApiResponse<Void>> toResponse(ErrorCode errorCode, List<ValidationError> errors) {
		return ResponseEntity.status(errorCode.getStatus())
			.body(ApiResponse.error(errorCode, errors));
	}

	// Spring이 넘겨준 헤더(405의 Allow, 415의 Accept 등)를 응답에 그대로 싣는다
	private ResponseEntity<Object> toObjectResponse(ErrorCode errorCode, List<ValidationError> errors,
		HttpHeaders headers) {
		return ResponseEntity.status(errorCode.getStatus())
			.headers(headers)
			.body(ApiResponse.error(errorCode, errors));
	}
}
