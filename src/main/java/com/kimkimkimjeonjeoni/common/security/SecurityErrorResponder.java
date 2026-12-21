package com.kimkimkimjeonjeoni.common.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;
import com.kimkimkimjeonjeoni.common.response.ApiResponse;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

/**
 * Security 필터 단계에서 나는 에러를 ApiResponse 형식으로 응답한다.
 *
 * <p>필터는 DispatcherServlet보다 먼저 실행되어 GlobalExceptionHandler가 잡지 못하므로,
 * 응답 본문을 여기서 직접 쓴다.
 */
@Component
@RequiredArgsConstructor
public class SecurityErrorResponder {

	private final ObjectMapper objectMapper;

	public void write(HttpServletResponse response, ErrorCode errorCode) throws IOException {
		if (response.isCommitted()) {
			return;
		}
		response.setStatus(errorCode.getStatus());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		ApiResponse<Void> body = ApiResponse.error(errorCode);
		response.getWriter().write(objectMapper.writeValueAsString(body));
	}
}
