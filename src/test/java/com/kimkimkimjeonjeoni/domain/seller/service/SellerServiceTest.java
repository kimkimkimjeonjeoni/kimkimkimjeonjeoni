package com.kimkimkimjeonjeoni.domain.seller.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;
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
}
