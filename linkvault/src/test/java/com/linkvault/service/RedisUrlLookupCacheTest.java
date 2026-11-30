package com.linkvault.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.linkvault.model.UrlRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RedisUrlLookupCacheTest {
    private StringRedisTemplate redis;
    private ValueOperations<String, String> values;
    private ObjectMapper mapper;
    private RedisUrlLookupCache cache;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redis = mock(StringRedisTemplate.class);
        values = mock(ValueOperations.class);
        mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        when(redis.opsForValue()).thenReturn(values);
        cache = new RedisUrlLookupCache(redis, mapper, 120);
    }

    @Test
    void cachesRecordsWithTtlAndResolvesCodesCaseInsensitively() throws Exception {
        UrlRecord record = new UrlRecord("id-1", "https://example.com", "AbC1234");
        cache.put(record);

        verify(values).set("linkvault:cache:url:abc1234", mapper.writeValueAsString(record), Duration.ofSeconds(120));

        when(values.get("linkvault:cache:url:abc1234")).thenReturn(mapper.writeValueAsString(record));
        assertEquals("https://example.com", cache.find("ABC1234").orElseThrow().getOriginalUrl());
    }

    @Test
    void evictsCacheEntryByCode() {
        cache.evict("AbC1234");

        verify(redis).delete("linkvault:cache:url:abc1234");
    }
}
