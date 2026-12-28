package com.kimkimkimjeonjeoni.common.websocket.payload;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * ACK이 필요한 모든 STOMP SEND 요청의 부모 클래스
 *
 * <p> 상속받는 모든 요청 DTO가 clientRequestId를 갖도록 강제 (클라에서 요청-ACK 매핑 시 필요)
 * <br> 중복 처리를 막아야하는 요청은 서버에서 멱등성 키로도 활용
 *
 * <p> StompExceptionHandler에서 실패 ACK 반환을 위해 사용하므로 추상 클래스가 아닌 일반 클래스로 사용
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StompRequest {

	@NotBlank(message = "clientRequestId는 필수입니다.")
	@Pattern(
		regexp = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}",
		message = "clientRequestId는 UUID 형식이어야 합니다.")
	private String clientRequestId;
}
