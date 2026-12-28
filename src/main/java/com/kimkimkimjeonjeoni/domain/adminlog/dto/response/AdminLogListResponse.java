package com.kimkimkimjeonjeoni.domain.adminlog.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.adminlog.entity.AdminLog;
import com.kimkimkimjeonjeoni.domain.adminlog.enums.AdminLogActorRole;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AdminLogListResponse {

	private final Long adminLogId;
	private final Long actorId;
	private final String actorName;
	private final AdminLogActorRole actorRole;
	private final String action;
	private final String targetType;
	private final Long targetId;
	private final String httpMethod;
	private final String requestUri;
	private final String ip;
	private final boolean success;
	private final String errorMessage;
	private final LocalDateTime createdAt;

	public static AdminLogListResponse from(AdminLog log) {
		return new AdminLogListResponse(log.getId(), log.getActorId(), log.getActorName(), log.getActorRole(),
			log.getAction(), log.getTargetType(), log.getTargetId(), log.getHttpMethod(), log.getRequestUri(),
			log.getIp(), log.isSuccess(), log.getErrorMessage(), log.getCreatedAt());
	}
}
