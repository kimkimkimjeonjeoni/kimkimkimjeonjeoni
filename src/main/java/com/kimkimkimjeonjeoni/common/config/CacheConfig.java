package com.kimkimkimjeonjeoni.common.config;

import java.time.Duration;

import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.response.CustomerProductResponse;

import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {

	public static final String PRODUCT_SEARCH = "productSearch";

	// 상품이 바뀌어도 캐시를 지우지 않으므로, 검색 결과가 늦게 반영되는 시간을 최대 1분으로 제한한다
	private static final Duration PRODUCT_SEARCH_TTL = Duration.ofMinutes(1);

	// 캐시마다 저장하는 타입과 TTL 이 달라서 이름을 등록한 캐시만 쓸 수 있게 한다
	@Bean
	public RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory) {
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
