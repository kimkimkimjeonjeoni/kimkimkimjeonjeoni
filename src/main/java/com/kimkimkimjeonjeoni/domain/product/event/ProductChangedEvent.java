package com.kimkimkimjeonjeoni.domain.product.event;

// 검색 결과에 보이는 상품 정보가 바뀌었다는 신호. 검색 캐시를 모두 지우므로 어떤 상품인지는 담지 않는다
public record ProductChangedEvent() {
}
