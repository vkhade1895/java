package springboot.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * Turns on Spring's cache annotations (@Cacheable, @CacheEvict), used in ProductService.
 *
 * <p>Keywords: caching, @EnableCaching, @Cacheable, @CacheEvict, cache manager, in-memory cache.
 *
 * <p>First written: 2026-12-01.
 */
// With no cache library or server on the classpath, Spring Boot uses a simple in-memory cache
// (a ConcurrentHashMap per cache name). It has no size limit and no expiry time: fine for
// study. Real apps use Caffeine (in memory, with limits) or Redis (shared by many servers).
@Configuration
@EnableCaching
public class CacheConfig {
}
