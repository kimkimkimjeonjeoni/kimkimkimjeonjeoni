package com.kimkimkimjeonjeoni.domain.seller.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.SellerErrorCode;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerSignupRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerSignupResponse;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SellerAuthService {

	private final SellerRepository sellerRepository;
	private final PasswordEncoder passwordEncoder;

	// 셀러 회원가입: 중복 확인 -> 비밀번호 암호화 -> 승인 대기(PENDING)로 저장
	@Transactional
	public SellerSignupResponse signup(SellerSignupRequest request) {
		if (sellerRepository.existsByLoginId(request.getLoginId())) {
			throw new BusinessException(SellerErrorCode.DUPLICATE_LOGIN_ID);
		}
		if (sellerRepository.existsByEmail(request.getEmail())) {
			throw new BusinessException(SellerErrorCode.DUPLICATE_EMAIL);
		}
		if (sellerRepository.existsByBusinessNumber(request.getBusinessNumber())) {
			throw new BusinessException(SellerErrorCode.DUPLICATE_BUSINESS_NUMBER);
		}

		String encodedPassword = passwordEncoder.encode(request.getPassword());
		Seller seller = Seller.create(request.getLoginId(), encodedPassword, request.getEmail(),
			request.getBusinessNumber(), request.getOwnerName(), request.getOwnerPhone(), request.getBusinessAddress());

		return SellerSignupResponse.from(sellerRepository.save(seller));
	}
}
