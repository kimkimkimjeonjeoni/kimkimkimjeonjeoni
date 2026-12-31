package com.kimkimkimjeonjeoni.infra.portone.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class PortOneCancelResponse {

	private Cancellation cancellation;

	@Getter
	@NoArgsConstructor
	public static class Cancellation {

		private String id;
		private String status;
	}
}
