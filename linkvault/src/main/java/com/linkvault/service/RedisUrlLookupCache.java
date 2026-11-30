package com.linkvault.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.linkvault.model.UrlRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.util.Optional;

@Component
@ConditionalOnProperty(name = "linkvault.cache.enabled", havingValue = "true")
public class RedisUrlLookupCache implements UrlLookupCache {
    private static final String KEY_PREFIX = "linkvault:cache:url:";

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final Duration ttl;

    public RedisUrlLookupCache(
            StringRedisTemplate redis,
            ObjectMapper mapper,
            @Value("${linkvault.cache.ttl-seconds:300}") long ttlSeconds) {
        if (ttlSeconds <= 0) throw new IllegalArgumentException("Redis cache TTL must be greater than zero");
        this.redis = redis;
        this.mapper = mapper;
        this.ttl = Duration.ofSeconds(ttlSeconds);
    }

    @Override
    public Optional<UrlRecord> find(String code) {
        String json = redis.opsForValue().get(cacheKey(code));
        if (json == null) return Optional.empty();
        try {
            return Optional.of(mapper.readValue(json, UrlRecord.class));
        } catch (IOException e) {
            throw new IllegalStateException("Could not read cached URL record for code: " + code, e);
        }
    }

    @Override
    public void put(UrlRecord record) {
        try {
            redis.opsForValue().set(cacheKey(record.getShortCode()), mapper.writeValueAsString(record), ttl);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not cache URL record: " + record.getShortCode(), e);
        }
    }

    @Override
    public void evict(String code) {
        redis.delete(cacheKey(code));
    }

    private String cacheKey(String code) {
        return KEY_PREFIX + code.toLowerCase(java.util.Locale.ROOT);
    }
}
