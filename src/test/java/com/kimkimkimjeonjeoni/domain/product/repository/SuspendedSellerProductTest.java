package com.kimkimkimjeonjeoni.domain.product.repository;

import static org.assertj.core.api.Assertions.*;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;

import jakarta.persistence.EntityManager;

// 실제 MySQL 이 필요하다: docker compose up -d mysql redis 후 실행
// @Transactional 로 테스트가 끝나면 롤백하므로 개발 DB 에 데이터가 남지 않는다
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
@Transactional
class SuspendedSellerProductTest {

	private static final PageRequest LATEST = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "id"));
	// 개발 DB 에 없는 카테고리 번호를 써서 다른 상품이 결과에 섞이지 않게 한다
	private static final List<Long> CATEGORY_IDS = List.of(987_654_321L);

	private final String keyword = "정지테스트" + UUID.randomUUID();

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private EntityManager entityManager;

	private Seller suspendedSeller;
	private Product hidden;
	private Product visible;

	@BeforeEach
	void setUp() {
		suspendedSeller = saveSeller("a", SellerStatus.SUSPENDED);
		hidden = saveApprovedProduct(suspendedSeller);
		visible = saveApprovedProduct(saveSeller("b", SellerStatus.APPROVED));
	}

	@Test
	@DisplayName("정지된 셀러의 상품은 목록과 검색에서 빠지고 전체 개수에도 포함되지 않는다")
	void findApprovedProductList_excludesSuspendedSeller() {
		assertThat(productRepository.findApprovedProductList(CATEGORY_IDS, LATEST).getContent())
			.containsExactly(visible);
		assertThat(productRepository.findApprovedProductList(null, LATEST).getContent())
			.contains(visible)
			.doesNotContain(hidden);
		assertThat(search().getContent()).containsExactly(visible);

		// 한 페이지가 가득 차면 count 쿼리가 따로 실행된다
		assertThat(productRepository.findApprovedProductList(CATEGORY_IDS, PageRequest.of(0, 1, LATEST.getSort()))
			.getTotalElements()).isEqualTo(1);
	}

	@Test
	@DisplayName("정지된 셀러의 상품은 상세에서 없는 상품으로 조회된다")
	void findApprovedProduct_excludesSuspendedSeller() {
		assertThat(productRepository.findApprovedProduct(hidden.getId())).isEmpty();
		assertThat(productRepository.findApprovedProduct(visible.getId())).contains(visible);
	}

	@Test
	@DisplayName("정지된 셀러의 상품은 좋아요 수를 늘리지 않는다")
	void increaseLikeCount_excludesSuspendedSeller() {
		assertThat(productRepository.increaseLikeCount(hidden.getId())).isZero();
		assertThat(productRepository.increaseLikeCount(visible.getId())).isEqualTo(1);
	}

	@Test
	@DisplayName("정지된 셀러의 상품은 주문할 상품 조회에서 빠지고 정지가 풀리면 다시 조회된다")
	void findAllOrderInfoByIdWithBrand_excludesSuspendedSeller() {
		assignBrand(hidden);
		assignBrand(visible);
		entityManager.flush();
		assertThat(findOrderableProductIds()).containsExactly(visible.getId());

		changeStatus(suspendedSeller, SellerStatus.APPROVED);
		entityManager.flush();
		assertThat(findOrderableProductIds()).containsExactlyInAnyOrder(hidden.getId(), visible.getId());
	}

	@Test
	@DisplayName("정지가 풀리면 상품을 따로 고치지 않아도 다시 보인다")
	void findApprovedProduct_sellerRestored_isVisibleAgain() {
		changeStatus(suspendedSeller, SellerStatus.APPROVED);
		entityManager.flush();

		assertThat(productRepository.findApprovedProduct(hidden.getId())).contains(hidden);
		assertThat(search().getContent()).containsExactly(visible, hidden);
	}

	private List<Long> findOrderableProductIds() {
		return productRepository.findAllOrderInfoByIdWithBrand(List.of(hidden.getId(), visible.getId()),
			ProductStatus.APPROVED).stream().map(ProductOrderInfo::getProductId).toList();
	}

	// 주문할 상품 조회는 브랜드를 함께 조회하므로 실제 브랜드가 필요하다
	private void assignBrand(Product product) {
		Brand brand = Brand.create("브랜드" + UUID.randomUUID().toString().substring(0, 12), product.getSellerId());
		entityManager.persist(brand);
		ReflectionTestUtils.setField(product, "brandId", brand.getId());
	}

	private Page<Product> search() {
		return productRepository.findApprovedProductList(keyword, null, null, null, null, LATEST);
	}

	private Seller saveSeller(String suffix, SellerStatus status) {
		String unique = suffix + UUID.randomUUID().toString().substring(0, 12);
		Seller seller = Seller.create(unique, "password", unique + "@example.com", unique, "대표", "010-0000-0000",
			"주소");
		changeStatus(seller, status);
		entityManager.persist(seller);
		return seller;
	}

	// 셀러 정지 기능이 아직 없어서 상태를 직접 바꾼다
	private void changeStatus(Seller seller, SellerStatus status) {
		ReflectionTestUtils.setField(seller, "status", status);
	}

	private Product saveApprovedProduct(Seller seller) {
		Product product = Product.create(seller.getId(), 10L, CATEGORY_IDS.get(0), keyword, 10000, "설명", 10, null);
		product.approve();
		return productRepository.save(product);
	}
}
