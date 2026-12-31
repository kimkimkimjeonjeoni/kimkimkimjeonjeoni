package com.kimkimkimjeonjeoni.infra.s3;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PresignedUpload {
	private final String uploadUrl;
	private final String key;
}
