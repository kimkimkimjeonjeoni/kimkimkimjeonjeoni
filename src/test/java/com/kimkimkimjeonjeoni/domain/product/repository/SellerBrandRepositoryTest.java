package com.kimkimkimjeonjeoni.domain.product.repository;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;

// 실제 MySQL 이 필요하다: docker compose up -d mysql redis 후 실행
// @Transactional 로 테스트가 끝나면 롤백하므로 개발 DB 에 데이터가 남지 않는다
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
@Transactional
class SellerBrandRepositoryTest {

	// 개발 DB 에 있는 셀러와 겹치지 않는 ID
	private static final Long SELLER_ID = 9_000_001L;

	@Autowired
	private SellerBrandRepository sellerBrandRepository;

	@Autowired
	private BrandRepository brandRepository;

	@Test
	@DisplayName("Brand.sellerId 로 셀러의 브랜드를 찾고, 다른 셀러의 브랜드는 찾지 않는다")
	void findBrandIdBySellerId_returnsOwnBrand() {
		Brand brand = brandRepository.save(Brand.create("브랜드조회테스트zq1", SELLER_ID));
		brandRepository.save(Brand.create("브랜드조회테스트zq2", SELLER_ID + 1));

		assertThat(sellerBrandRepository.findBrandIdBySellerId(SELLER_ID)).contains(brand.getId());
	}

	@Test
	@DisplayName("브랜드가 없거나 삭제된 셀러는 비어 있는 값을 받는다")
	void findBrandIdBySellerId_withoutActiveBrand_isEmpty() {
		assertThat(sellerBrandRepository.findBrandIdBySellerId(SELLER_ID)).isEmpty();

		Brand brand = Brand.create("브랜드조회테스트zq3", SELLER_ID);
		brand.softDelete();
		brandRepository.save(brand);

		assertThat(sellerBrandRepository.findBrandIdBySellerId(SELLER_ID)).isEmpty();
	}
}
