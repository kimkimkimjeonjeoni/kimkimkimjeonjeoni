package com.kimkimkimjeonjeoni.domain.adminlog.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// 관리자 로그를 남길 컨트롤러 메서드에 붙인다. 실제 저장은 AdminLogAspect가 한다
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
// 포매터(어노테이션 { 앞 공백 제거)와 checkstyle(공백 필요) 규칙이 달라서 선언 줄만 포매터를 끈다
// @formatter:off
public @interface AdminLog {
	// @formatter:on

	// 행위 이름 (예: SELLER_APPROVE)
	String action();

	// 대상 종류 (예: SELLER, COUPON)
	String targetType() default "";

	// 대상 ID를 꺼낼 메서드 파라미터 이름 (예: sellerId). 없으면 응답의 targetIdField에서 꺼낸다
	String targetIdParam() default "";

	// 생성 API처럼 ID가 응답에만 있을 때, 응답 data의 필드 이름 (예: couponId)
	String targetIdField() default "";
}
