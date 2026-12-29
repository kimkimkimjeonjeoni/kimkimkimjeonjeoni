package com.kimkimkimjeonjeoni.domain.timesale.entity;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.TimeSaleErrorCode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "time_sales", indexes = @Index(name = "idx_time_sale_start_end", columnList = "start_at, end_at"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TimeSale {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// 관리용 이름 (선택)
	@Column(length = 50)
	private String name;

	@Column(nullable = false)
	private LocalDateTime startAt;

	@Column(nullable = false)
	private LocalDateTime endAt;

	// 다른 도메인(admin) → ID 참조
	@Column(nullable = false)
	private Long createdByAdminId;

	@Builder(access = AccessLevel.PRIVATE)
	private TimeSale(String name, LocalDateTime startAt, LocalDateTime endAt, Long createdByAdminId) {
		this.name = name;
		this.startAt = startAt;
		this.endAt = endAt;
		this.createdByAdminId = createdByAdminId;
	}

	public static TimeSale create(String name, LocalDateTime startAt, LocalDateTime endAt, Long createdByAdminId) {
		return TimeSale.builder()
			.name(name)
			.startAt(startAt)
			.endAt(endAt)
			.createdByAdminId(createdByAdminId)
			.build();
	}

	// 진행 중인지 확인 (startAt <= now <= endAt)
	public void validateInProgress(LocalDateTime now) {
		if (now.isBefore(startAt) || now.isAfter(endAt)) {
			throw new BusinessException(TimeSaleErrorCode.TIME_SALE_NOT_IN_PROGRESS);
		}
	}
}
