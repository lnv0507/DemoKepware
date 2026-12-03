package com.udc.demo.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.udc.demo.cache.CacheNames;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {

        CaffeineCacheManager cacheManager =
                new CaffeineCacheManager(
                        CacheNames.CHANNELS,
                        CacheNames.CHANNEL_LIST,
                        CacheNames.DEVICES,
                        CacheNames.DEVICE_LIST,
                        CacheNames.SIGNALS,
                        CacheNames.SIGNAL_LIST,
                        CacheNames.LATEST_SIGNAL_VALUES);

        cacheManager.setCaffeine(
                Caffeine.newBuilder()
                        .maximumSize(10_000)
                        .expireAfterAccess(
                                Duration.ofMinutes(10))
                        .recordStats());

        return cacheManager;
    }
}