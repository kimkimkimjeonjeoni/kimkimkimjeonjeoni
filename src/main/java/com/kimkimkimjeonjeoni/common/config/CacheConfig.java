package com.kimkimkimjeonjeoni.common.config;

import java.time.Duration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.response.CustomerProductResponse;

import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {

	public static final String PRODUCT_SEARCH = "productSearch";

	// 상품이 바뀌면 캐시를 지우지만, 삭제에 실패하거나 좋아요 수처럼 지우지 않는 변경도 있으므로 최대 1분만 저장한다
	private static final Duration PRODUCT_SEARCH_TTL = Duration.ofMinutes(1);

	// 검색 조건이 다양해도 서버 메모리를 계속 차지하지 않도록 로컬 캐시의 개수를 제한한다
	private static final long PRODUCT_SEARCH_MAX_SIZE = 1_000;

	// 로컬 캐시: 서버 메모리에 저장해 가장 빠르지만, 서버가 여러 대면 서버마다 결과가 다를 수 있다
	@Bean
	@ConditionalOnProperty(name = "spring.cache.type", havingValue = "caffeine")
	public CaffeineCacheManager localCacheManager() {
		CaffeineCacheManager cacheManager = new CaffeineCacheManager(PRODUCT_SEARCH);
		cacheManager.setAllowNullValues(false);
		cacheManager.setCaffeine(Caffeine.newBuilder()
			.expireAfterWrite(PRODUCT_SEARCH_TTL)
			.maximumSize(PRODUCT_SEARCH_MAX_SIZE));
		return cacheManager;
	}

	// Redis 캐시: 여러 서버가 같은 결과를 함께 쓴다
	// 캐시마다 저장하는 타입과 TTL 이 달라서 이름을 등록한 캐시만 쓸 수 있게 한다
	@Bean
	@ConditionalOnProperty(name = "spring.cache.type", havingValue = "redis", matchIfMissing = true)
	public RedisCacheManager redisCacheManager(RedisConnectionFactory connectionFactory) {
		JsonMapper jsonMapper = JsonMapper.builder().build();
		JavaType productPage = jsonMapper.getTypeFactory()
			.constructParametricType(PageResponse.class, CustomerProductResponse.class);
		return RedisCacheManager.builder(connectionFactory)
			.disableCreateOnMissingCache()
			.withCacheConfiguration(PRODUCT_SEARCH, RedisCacheConfiguration.defaultCacheConfig()
				.entryTtl(PRODUCT_SEARCH_TTL)
				.disableCachingNullValues()
				.serializeValuesWith(
					SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(jsonMapper, productPage))))
			.build();
	}

	// Redis 에 문제가 생기면 예외를 던지지 않고 로그만 남겨, 캐시 없이 DB 에서 조회하게 한다
	@Override
	public CacheErrorHandler errorHandler() {
		return new LoggingCacheErrorHandler();
	}
}
