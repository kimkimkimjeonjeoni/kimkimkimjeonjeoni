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
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.product.entity.Product;

// 실제 MySQL 이 필요하다: docker compose up -d mysql redis 후 실행
// @Transactional 로 테스트가 끝나면 롤백하므로 개발 DB 에 데이터가 남지 않는다
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
@Transactional
class ProductSearchRepositoryTest {

	// 개발 DB 에 있는 다른 상품이 결과에 섞이지 않도록 실행할 때마다 다른 검색어를 쓴다
	private static final String KEYWORD = "검색테스트" + UUID.randomUUID();
	private static final PageRequest LATEST = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "id"));

	@Autowired
	private ProductRepository productRepository;

	@BeforeEach
	void setUp() {
		saveApproved(KEYWORD + " 반소매", 1L, 10L, 10000);
		saveApproved("여름 " + KEYWORD + " 긴소매", 2L, 10L, 20000);
		saveApproved(KEYWORD + " 100% 면", 2L, 20L, 30000);
		saveApproved("관계없는 상품", 1L, 10L, 10000);
	}

	@Test
	@DisplayName("상품명 어디에 있든 검색어가 포함된 상품을 최신순으로 찾는다")
	void findApprovedProductList_keywordOnly() {
		assertThat(search(KEYWORD, null, null, null, null)).containsExactly(
			KEYWORD + " 100% 면", "여름 " + KEYWORD + " 긴소매", KEYWORD + " 반소매");
	}

	@Test
	@DisplayName("승인 대기·반려·삭제된 상품은 검색되지 않는다")
	void findApprovedProductList_excludesHiddenProducts() {
		productRepository.save(product(KEYWORD + " 대기", 1L, 10L, 10000));
		Product rejected = product(KEYWORD + " 반려", 1L, 10L, 10000);
		rejected.reject("사유");
		productRepository.save(rejected);
		Product removed = product(KEYWORD + " 삭제", 1L, 10L, 10000);
		removed.approve();
		removed.remove();
		productRepository.save(removed);

		assertThat(search(KEYWORD, null, null, null, null)).hasSize(3);
	}

	@Test
	@DisplayName("카테고리·브랜드·가격 조건은 값이 있을 때만 함께 적용되고 가격 경계값을 포함한다")
	void findApprovedProductList_optionalConditions() {
		assertThat(search(KEYWORD, List.of(2L), null, null, null)).hasSize(2);
		assertThat(search(KEYWORD, List.of(2L), 10L, null, null)).containsExactly("여름 " + KEYWORD + " 긴소매");
		assertThat(search(KEYWORD, null, null, 10000L, 20000L)).hasSize(2);
		assertThat(search(KEYWORD, null, null, 20001L, null)).containsExactly(KEYWORD + " 100% 면");
	}

	@Test
	@DisplayName("int 범위를 넘는 가격도 가격 조건으로 찾는다")
	void findApprovedProductList_priceOverIntRange() {
		saveApproved(KEYWORD + " 고가", 1L, 10L, 3_000_000_000L);

		assertThat(search(KEYWORD, null, null, 2_500_000_000L, null)).containsExactly(KEYWORD + " 고가");
	}

	@Test
	@DisplayName("검색어의 % 와 _ 는 와일드카드가 아니라 글자로 찾는다")
	void findApprovedProductList_escapesWildcards() {
		assertThat(search(KEYWORD + " 100%", null, null, null, null)).containsExactly(KEYWORD + " 100% 면");
		assertThat(search(KEYWORD + "%면", null, null, null, null)).isEmpty();
		assertThat(search(KEYWORD + "_반소매", null, null, null, null)).isEmpty();
	}

	@Test
	@DisplayName("특수문자(_, !, 역슬래시)가 들어간 상품명을 그 문자로 찾는다")
	void findApprovedProductList_specialCharacters() {
		for (String special : List.of("_", "!", "\\")) {
			String name = KEYWORD + special + "특수";
			saveApproved(name, 1L, 10L, 10000);

			assertThat(search(KEYWORD + special, null, null, null, null)).containsExactly(name);
		}
	}

	@Test
	@DisplayName("가격이 같은 상품이 여러 페이지에 걸쳐도 중복되거나 빠지지 않는다")
	void findApprovedProductList_samePrice_pagesDoNotOverlap() {
		for (int i = 0; i < 7; i++) {
			saveApproved(KEYWORD + " 동일가 " + i, 1L, 10L, 5000);
		}
		Sort byPrice = Sort.by("price");

		Page<Product> first = productRepository.findApprovedProductList(KEYWORD, null, null, null, null,
			PageRequest.of(0, 5, byPrice));
		Page<Product> second = productRepository.findApprovedProductList(KEYWORD, null, null, null, null,
			PageRequest.of(1, 5, byPrice));

		assertThat(first.getTotalElements()).isEqualTo(10);
		assertThat(first.getContent()).extracting(Product::getPrice).containsOnly(5000L);
		assertThat(first.getContent()).extracting(Product::getId)
			.isSortedAccordingTo((a, b) -> Long.compare(b, a))
			.doesNotContainAnyElementsOf(second.getContent().stream().map(Product::getId).toList());
		assertThat(second.getContent()).hasSize(5);
	}

	private List<String> search(String keyword, List<Long> categoryIds, Long brandId, Long minPrice,
		Long maxPrice) {
		return productRepository.findApprovedProductList(keyword, categoryIds, brandId, minPrice, maxPrice, LATEST)
			.map(Product::getName)
			.getContent();
	}

	private void saveApproved(String name, Long categoryId, Long brandId, long price) {
		Product product = product(name, categoryId, brandId, price);
		product.approve();
		productRepository.save(product);
	}

	private Product product(String name, Long categoryId, Long brandId, long price) {
		return Product.create(1L, brandId, categoryId, name, price, "설명", 10, null);
	}
}
