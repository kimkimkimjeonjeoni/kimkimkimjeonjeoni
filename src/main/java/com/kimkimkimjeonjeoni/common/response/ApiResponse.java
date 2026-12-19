package com.kimkimkimjeonjeoni.common.response;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 공통 응답 형식.
 *
 * <p>body의 status는 실제 HTTP 상태와 같아야 하므로, 컨트롤러는 201 등 200이 아닌 응답에서
 * {@code ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(data))}처럼 상태를 함께 지정한다.
 */
@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"status", "code", "message", "timestamp", "data", "validationErrors"})
public class ApiResponse<T> {

	private static final String SUCCESS_CODE = "SUCCESS";

	private final int status;
	private final String code;
	private final String message;
	private final LocalDateTime timestamp;
	private final T data;
	private final List<ValidationError> validationErrors;

	// 성공 응답용: message, validationErrors 없음
	private ApiResponse(HttpStatus status, T data) {
		this.status = status.value();
		this.code = SUCCESS_CODE;
		this.message = null;
		this.timestamp = LocalDateTime.now();
		this.data = data;
		this.validationErrors = null;
	}

	// 에러 응답용: data 없음
	private ApiResponse(ErrorCode errorCode, List<ValidationError> validationErrors) {
		this.status = errorCode.getStatus();
		this.code = errorCode.getCode();
		this.message = errorCode.getMessage();
		this.timestamp = LocalDateTime.now();
		this.data = null;
		this.validationErrors = validationErrors;
	}

	public static <T> ApiResponse<T> ok(T data) {
		return new ApiResponse<>(HttpStatus.OK, data);
	}

	public static ApiResponse<Void> ok() {
		return new ApiResponse<>(HttpStatus.OK, null);
	}

	public static <T> ApiResponse<T> created(T data) {
		return new ApiResponse<>(HttpStatus.CREATED, data);
	}

	public static ApiResponse<Void> error(ErrorCode errorCode) {
		return new ApiResponse<>(errorCode, null);
	}

	public static ApiResponse<Void> error(ErrorCode errorCode, List<ValidationError> validationErrors) {
		return new ApiResponse<>(errorCode, validationErrors);
	}

	/**
	 * Bean Validation 실패 항목. field는 실패한 필드(또는 파라미터) 이름, message는 실패 사유.
	 */
	@Getter
	@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
	public static class ValidationError {

		private final String field;
		private final String message;

		public static ValidationError of(String field, String message) {
			return new ValidationError(field, message);
		}
	}
}
