package com.kimkimkimjeonjeoni.domain.brand;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.BrandErrorCode;
import com.kimkimkimjeonjeoni.domain.brand.dto.request.BrandCreateRequest;
import com.kimkimkimjeonjeoni.domain.brand.dto.response.BrandResponse;
import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;
import com.kimkimkimjeonjeoni.domain.brand.service.BrandService;

@ExtendWith(MockitoExtension.class)
class BrandServiceTest {

	@Mock
	private BrandRepository brandRepository;

	@InjectMocks
	private BrandService brandService;

	@Test
	@DisplayName("브랜드 생성 시 이름 앞뒤 공백을 제거하고 저장한다")
	void createBrand_normalizesNameAndSaves() {
		// given
		Long sellerId = 1L;
		BrandCreateRequest request = new BrandCreateRequest();
		ReflectionTestUtils.setField(request, "name", "  아디다스  ");
		given(brandRepository.existsByName("아디다스")).willReturn(false);
		given(brandRepository.existsBySellerId(sellerId)).willReturn(false);
		given(brandRepository.save(any(Brand.class))).willAnswer(invocation -> invocation.getArgument(0));

		// when
		BrandResponse response = brandService.createBrand(sellerId, request);

		// then
		assertThat(response).isNotNull();
		then(brandRepository).should().existsByName("아디다스");
		then(brandRepository).should().save(argThat(brand -> brand.getName().equals("아디다스") && !brand.isDeleted()));
	}

	@Test
	@DisplayName("브랜드명이 중복되면 409 예외(DUPLICATE_BRAND_NAME)가 발생한다")
	void createBrand_duplicateName_throwsConflict() {
		// given
		Long sellerId = 1L;
		BrandCreateRequest request = new BrandCreateRequest();
		ReflectionTestUtils.setField(request, "name", "나이키");
		given(brandRepository.existsByName("나이키")).willReturn(true);

		// when & then
		assertThatThrownBy(() -> brandService.createBrand(sellerId, request))
			.isInstanceOf(BusinessException.class)
			.extracting(ex -> ((BusinessException)ex).getErrorCode())
			.isEqualTo(BrandErrorCode.DUPLICATE_BRAND_NAME);

		then(brandRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("브랜드 목록 페이징 조회가 정상 동작한다")
	void getBrands_returnsPagedResponse() {
		// given
		Pageable pageable = PageRequest.of(0, 20);
		Brand brand = Brand.create("나이키", 1L);
		Page<Brand> page = new PageImpl<>(List.of(brand), pageable, 1);
		given(brandRepository.findAllByDeletedAtIsNull(pageable)).willReturn(page);

		// when
		var response = brandService.getBrands(pageable);

		// then
		assertThat(response).isNotNull();
		then(brandRepository).should().findAllByDeletedAtIsNull(pageable);
	}

	@Test
	@DisplayName("존재하지 않는 브랜드 상세 조회 시 예외가 발생한다")
	void getBrandDetail_notFound_throwsException() {
		// given
		Long brandId = 999L;
		given(brandRepository.findByIdAndDeletedAtIsNull(brandId)).willReturn(Optional.empty());

		// when & then
		assertThatThrownBy(() -> brandService.getBrandDetail(brandId))
			.isInstanceOf(BusinessException.class);
	}

	@Test
	@DisplayName("브랜드 삭제 시 소프트 딜리트로 deletedAt이 기록된다")
	void deleteBrand_softDeletesBrand() {
		// given
		Long sellerId = 1L;
		Long brandId = 1L;
		Brand brand = Brand.create("나이키", 1L);
		given(brandRepository.findByIdAndDeletedAtIsNull(brandId)).willReturn(Optional.of(brand));

		// when
		brandService.deleteBrand(sellerId, brandId);

		// then
		assertThat(brand.isDeleted()).isTrue();
		assertThat(brand.getDeletedAt()).isNotNull();
	}

	@Test
	@DisplayName("다른 셀러의 브랜드를 삭제하려 하면 BRAND_FORBIDDEN 예외가 발생한다")
	void deleteBrand_forbiddenWhenNotOwner() {
		// given
		Long ownerId = 1L;
		Long otherSellerId = 2L;
		Long brandId = 1L;
		Brand brand = Brand.create("나이키", ownerId);
		given(brandRepository.findByIdAndDeletedAtIsNull(brandId)).willReturn(Optional.of(brand));

		// when & then
		assertThatThrownBy(() -> brandService.deleteBrand(otherSellerId, brandId))
			.isInstanceOf(BusinessException.class)
			.satisfies(ex -> assertThat(((BusinessException)ex).getErrorCode())
				.isEqualTo(BrandErrorCode.BRAND_FORBIDDEN));
		assertThat(brand.isDeleted()).isFalse();
	}

	@Test
	@DisplayName("이미 브랜드를 등록한 셀러(삭제한 경우 포함)는 새로 생성할 수 없다")
	void createBrand_sellerAlreadyHasBrand_throwsException() {
		// given
		Long sellerId = 1L;
		BrandCreateRequest request = new BrandCreateRequest();
		ReflectionTestUtils.setField(request, "name", "아디다스");
		given(brandRepository.existsBySellerId(sellerId)).willReturn(true);

		// when & then
		assertThatThrownBy(() -> brandService.createBrand(sellerId, request))
			.isInstanceOf(BusinessException.class)
			.satisfies(ex -> assertThat(((BusinessException)ex).getErrorCode())
				.isEqualTo(BrandErrorCode.BRAND_ALREADY_EXISTS));
		then(brandRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("본인이 삭제한 브랜드를 복구하면 deletedAt이 초기화된다")
	void restoreBrand_restoresDeletedBrand() {
		// given
		Long sellerId = 1L;
		Long brandId = 1L;
		Brand brand = Brand.create("나이키", sellerId);
		brand.softDelete();
		given(brandRepository.findById(brandId)).willReturn(Optional.of(brand));

		// when
		brandService.restoreBrand(sellerId, brandId);

		// then
		assertThat(brand.isDeleted()).isFalse();
	}

	@Test
	@DisplayName("다른 셀러의 브랜드를 복구하려 하면 BRAND_FORBIDDEN 예외가 발생한다")
	void restoreBrand_forbiddenWhenNotOwner() {
		// given
		Long ownerId = 1L;
		Long otherSellerId = 2L;
		Long brandId = 1L;
		Brand brand = Brand.create("나이키", ownerId);
		brand.softDelete();
		given(brandRepository.findById(brandId)).willReturn(Optional.of(brand));

		// when & then
		assertThatThrownBy(() -> brandService.restoreBrand(otherSellerId, brandId))
			.isInstanceOf(BusinessException.class)
			.satisfies(ex -> assertThat(((BusinessException)ex).getErrorCode())
				.isEqualTo(BrandErrorCode.BRAND_FORBIDDEN));
		assertThat(brand.isDeleted()).isTrue();
	}
}
