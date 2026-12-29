package com.kimkimkimjeonjeoni.domain.category.repository;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.category.entity.Category;

// 동시 요청이 서비스의 중복 검사를 함께 통과한 상황: 검사 없이 바로 저장해도 DB 가 막아야 한다
// 실제 MySQL 이 필요하다: docker compose up -d mysql redis 후 실행 (끝나면 롤백)
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
@Transactional
class CategoryUniqueNameTest {

	private static final String NAME = "유니크테스트zq";

	@Autowired
	private CategoryRepository categoryRepository;

	@Test
	@DisplayName("parentId 가 null 인 대분류도 같은 이름으로 두 번 저장할 수 없다")
	void save_duplicateTopCategory_throws() {
		categoryRepository.saveAndFlush(Category.create(NAME, null, 0));

		assertThatThrownBy(() -> categoryRepository.saveAndFlush(Category.create(NAME, null, 1)))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@DisplayName("같은 상위 카테고리 아래에 같은 이름을 두 번 저장할 수 없다")
	void save_duplicateChildCategory_throws() {
		Category parent = categoryRepository.saveAndFlush(Category.create(NAME, null, 0));
		categoryRepository.saveAndFlush(Category.create("자식zq", parent, 0));

		assertThatThrownBy(() -> categoryRepository.saveAndFlush(Category.create("자식zq", parent, 1)))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@DisplayName("상위 카테고리가 다르면 같은 이름을 쓸 수 있다")
	void save_sameNameUnderDifferentParent_succeeds() {
		Category first = categoryRepository.saveAndFlush(Category.create(NAME + "1", null, 0));
		Category second = categoryRepository.saveAndFlush(Category.create(NAME + "2", null, 0));
		categoryRepository.saveAndFlush(Category.create("자식zq", first, 0));

		assertThatCode(() -> categoryRepository.saveAndFlush(Category.create("자식zq", second, 0)))
			.doesNotThrowAnyException();
	}
}
