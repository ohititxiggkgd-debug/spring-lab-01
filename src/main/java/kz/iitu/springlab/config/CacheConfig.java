package kz.iitu.springlab.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/** Lab 13: caching is enabled in its own configuration class, not on the application class. */
@Configuration
@EnableCaching
class CacheConfig {
}
