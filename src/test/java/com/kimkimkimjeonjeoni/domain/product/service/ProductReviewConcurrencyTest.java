package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductApproveRequest;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

// 실제 MySQL 이 필요하다: docker compose up -d mysql redis 후 실행
// 여러 트랜잭션이 필요해 롤백할 수 없으므로, 만든 데이터는 테스트가 끝나면 직접 지운다
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
class ProductReviewConcurrencyTest {

	private static final Long ADMIN_ID = 9_000_001L;

	@Autowired
	private AdminProductService adminProductService;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PlatformTransactionManager transactionManager;

	private Long productId;

	@BeforeEach
	void setUp() {
		productId = productRepository
			.save(Product.create(9_000_001L, 1L, 1L, "심사동시성테스트", 19000, "설명", 10, null)).getId();
	}

	@AfterEach
	void tearDown() {
		jdbcTemplate.update("delete from product_review_histories where product_id = ?", productId);
		productRepository.deleteById(productId);
	}

	@Test
	@DisplayName("셀러가 내용을 저장하는 중에 관리자가 승인하면, 바뀐 내용을 승인하거나 되돌리지 않고 409를 던진다")
	void approveProduct_duringSellerUpdate_doesNotApproveUnseenContent() {
		CompletableFuture<?> approval = new TransactionTemplate(transactionManager).execute(status -> {
			// 셀러가 내용을 바꿨지만 아직 커밋하지 않은 상태
			productRepository.findByIdForUpdate(productId).orElseThrow().update("바뀐 이름", null, 1L, null);
			productRepository.flush();
			CompletableFuture<?> future = CompletableFuture
				.supplyAsync(() -> adminProductService.approveProduct(ADMIN_ID, productId, seenBeforeUpdate()));
			// 승인은 셀러의 저장이 끝날 때까지 락을 기다린다
			assertThatThrownBy(() -> future.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);
			return future;
		});

		assertThatThrownBy(() -> approval.get(10, TimeUnit.SECONDS)).cause()
			.extracting("errorCode").isEqualTo(ProductErrorCode.PRODUCT_CONTENT_CHANGED);
		Product product = productRepository.findById(productId).orElseThrow();
		assertThat(product.getStatus()).isEqualTo(ProductStatus.PENDING);
		assertThat(product.getName()).isEqualTo("바뀐 이름");
	}

	private ProductApproveRequest seenBeforeUpdate() {
		ProductApproveRequest request = new ProductApproveRequest();
		ReflectionTestUtils.setField(request, "contentVersion", 0);
		return request;
	}
}
