package kz.iitu.springlab.lab13;

import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@EnableCaching
@Profile("lab13")
class Lab13CacheConfiguration {
    @Bean
    RedisCacheManagerBuilderCustomizer catalogueCache() {
        return builder -> builder.transactionAware().enableStatistics();
    }
}
