package com.kimkimkimjeonjeoni.infra.portone.dto;

import com.kimkimkimjeonjeoni.infra.portone.config.PortOneProperties;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PortOneConfigResponse {
	private final String storeId;
	private final String channelKey;

	public static PortOneConfigResponse from(PortOneProperties properties) {
		return new PortOneConfigResponse(properties.getStoreId(), properties.getChannelKey());
	}
}
