package com.kimkimkimjeonjeoni.domain.customer.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;

public interface CustomerSearchRepository {

	// 조건이 null 이면 적용하지 않는다 (탈퇴한 회원도 포함)
	Page<Customer> findCustomerList(String keyword, GradeName grade, Sort.Direction direction,
		Pageable pageable);
}
