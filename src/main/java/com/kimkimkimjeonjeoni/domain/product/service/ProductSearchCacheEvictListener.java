package com.kimkimkimjeonjeoni.domain.product.service;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.kimkimkimjeonjeoni.common.config.CacheConfig;
import com.kimkimkimjeonjeoni.domain.product.event.ProductChangedEvent;

@Component
public class ProductSearchCacheEvictListener {

	// 커밋 전에 지우면 그 사이 다른 검색이 이전 정보를 다시 저장할 수 있으므로, 커밋된 뒤에 지운다
	// 어떤 검색 결과에 그 상품이 있는지 알 수 없어서 검색 캐시를 모두 지운다
	@CacheEvict(cacheNames = CacheConfig.PRODUCT_SEARCH, allEntries = true)
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void evictProductSearchCache(ProductChangedEvent event) {
	}
}
