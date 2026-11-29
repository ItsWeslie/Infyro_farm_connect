package com.infyro.ifc.config;

import com.infyro.ifc.security.ratelimit.BucketFactory;
import com.infyro.ifc.security.ratelimit.BucketStore;
import com.infyro.ifc.security.ratelimit.CaffeineBucketStore;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(RateLimitProperties.class)
public class RateLimitConfig {

    @Bean
    public BucketFactory bucketFactory(RateLimitProperties properties) {
        return new BucketFactory(properties);
    }

    @Bean
    public BucketStore bucketStore(
            BucketFactory factory,
            RateLimitProperties properties
    ) {
        return new CaffeineBucketStore(factory, properties);
    }
}
