package com.kimkimkimjeonjeoni.domain.seller.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.SellerErrorCode;
import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerMeUpdateRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerMeResponse;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

@SpringBootTest
class SellerServiceTest {

	@Autowired
	private SellerService sellerService;

	@Autowired
	private SellerRepository sellerRepository;

	@Autowired
	private BrandRepository brandRepository;

	private String suffix;
	private Seller seller;

	@BeforeEach
	void setUp() {
		// 아이디·이메일·사업자번호는 UNIQUE라서 실행할 때마다 다른 값을 쓴다 (사업자번호 형식 123-45-67890)
		suffix = String.format("%05d", System.nanoTime() % 100_000L);
		seller = sellerRepository.save(Seller.create("me" + suffix, "encoded", "me" + suffix + "@test.com",
			"888-88-" + suffix, "내정보", "010-8888-8888", "서울"));
	}

	@AfterEach
	void tearDown() {
		brandRepository.findBySellerId(seller.getId()).ifPresent(brandRepository::delete);
		sellerRepository.deleteById(seller.getId());
	}

	@Test
	@DisplayName("내 정보를 조회하면 셀러 정보와 내 브랜드가 함께 나온다")
	void findMe_withBrand() {
		Brand brand = brandRepository.save(Brand.create("내정보브랜드" + suffix, seller.getId()));

		SellerMeResponse response = sellerService.findMe(seller.getId());

		assertThat(response.getSellerId()).isEqualTo(seller.getId());
		assertThat(response.getLoginId()).isEqualTo(seller.getLoginId());
		assertThat(response.getStatus()).isEqualTo(SellerStatus.PENDING);
		assertThat(response.getBrandId()).isEqualTo(brand.getId());
		assertThat(response.getBrandName()).isEqualTo(brand.getName());
	}

	@Test
	@DisplayName("브랜드를 아직 만들지 않았으면 brandId, brandName은 null이다")
	void findMe_withoutBrand() {
		SellerMeResponse response = sellerService.findMe(seller.getId());

		assertThat(response.getBrandId()).isNull();
		assertThat(response.getBrandName()).isNull();
	}

	@Test
	@DisplayName("보낸 필드만 수정되고, 보내지 않은 필드는 그대로다")
	void updateMe_onlySentFields() {
		SellerMeResponse response = sellerService.updateMe(seller.getId(),
			updateRequest(null, null, "010-1111-2222", "부산"));

		assertThat(response.getOwnerPhone()).isEqualTo("010-1111-2222");
		assertThat(response.getBusinessAddress()).isEqualTo("부산");
		assertThat(response.getEmail()).isEqualTo(seller.getEmail());
		assertThat(response.getOwnerName()).isEqualTo(seller.getOwnerName());
	}

	@Test
	@DisplayName("다른 셀러가 쓰는 이메일로 바꾸면 SELLER-004를 던지고, 내 이메일 그대로면 통과한다")
	void updateMe_duplicateEmail() {
		Seller other = sellerRepository.save(Seller.create("ot" + suffix, "encoded", "ot" + suffix + "@test.com",
			"777-77-" + suffix, "다른셀러", "010-7777-7777", "서울"));
		try {
			assertThatThrownBy(() -> sellerService.updateMe(seller.getId(),
				updateRequest(other.getEmail(), null, null, null)))
				.isInstanceOf(BusinessException.class)
				.satisfies(e -> assertThat(((BusinessException)e).getErrorCode())
					.isEqualTo(SellerErrorCode.DUPLICATE_EMAIL));

			SellerMeResponse response = sellerService.updateMe(seller.getId(),
				updateRequest(seller.getEmail(), "새이름", null, null));
			assertThat(response.getOwnerName()).isEqualTo("새이름");
		} finally {
			sellerRepository.deleteById(other.getId());
		}
	}

	private SellerMeUpdateRequest updateRequest(String email, String ownerName, String ownerPhone,
		String businessAddress) {
		SellerMeUpdateRequest request = new SellerMeUpdateRequest();
		ReflectionTestUtils.setField(request, "email", email);
		ReflectionTestUtils.setField(request, "ownerName", ownerName);
		ReflectionTestUtils.setField(request, "ownerPhone", ownerPhone);
		ReflectionTestUtils.setField(request, "businessAddress", businessAddress);
		return request;
	}
}
