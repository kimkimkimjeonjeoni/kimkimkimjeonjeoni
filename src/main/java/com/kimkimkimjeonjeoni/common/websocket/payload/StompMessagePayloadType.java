package com.kimkimkimjeonjeoni.common.websocket.payload;

/**
 * STOMP MESSAGE 프레임 payload 이벤트 타입 명세
 *
 * <p> 같은 구독 경로로 여러 이벤트가 전달될 수 있기에 해당 타입으로 구분한다.
 */
public enum StompMessagePayloadType {

	// 공통
	ACK_SUCCESS,
	ACK_FAIL,

	// Conversation
	CONVERSATION_NEW_MESSAGE,
	CONVERSATION_READ;
}
