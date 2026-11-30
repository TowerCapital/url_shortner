package com.linkvault.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.linkvault.model.UrlRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RedisUrlRepositoryTest {
    private static final String RECORD_KEY = "linkvault:urls:record:url-1";
    private static final String RECORD_IDS_KEY = "linkvault:urls:ids";

    private StringRedisTemplate redis;
    private ValueOperations<String, String> values;
    private SetOperations<String, String> sets;
    private ObjectMapper mapper;
    private RedisUrlRepository repository;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redis = mock(StringRedisTemplate.class);
        values = mock(ValueOperations.class);
        sets = mock(SetOperations.class);
        mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        when(redis.opsForValue()).thenReturn(values);
        when(redis.opsForSet()).thenReturn(sets);
        repository = new RedisUrlRepository(redis, mapper);
    }

    @Test
    void savesSerializedRecordAndAddsIdToIndex() throws Exception {
        UrlRecord record = new UrlRecord("url-1", "https://example.com", "example");

        assertSame(record, repository.save(record));

        verify(values).set(RECORD_KEY, mapper.writeValueAsString(record));
        verify(sets).add(RECORD_IDS_KEY, "url-1");
    }

    @Test
    void findsRecordsByCaseInsensitiveCodeFromRedisIndex() throws Exception {
        UrlRecord record = new UrlRecord("url-1", "https://example.com", "Example");
        when(sets.members(RECORD_IDS_KEY)).thenReturn(Set.of("url-1"));
        when(values.get(RECORD_KEY)).thenReturn(mapper.writeValueAsString(record));

        assertEquals(record.getOriginalUrl(), repository.findByCode("example").orElseThrow().getOriginalUrl());
    }

    @Test
    void deletesRecordAndRemovesIdFromIndex() {
        repository.deleteById("url-1");

        verify(redis).delete(RECORD_KEY);
        verify(sets).remove(RECORD_IDS_KEY, "url-1");
    }

    @Test
    void allocatesIdsUsingRedisAtomicIncrement() {
        when(values.increment("linkvault:urls:sequence")).thenReturn(42L);

        assertEquals(42, repository.nextId());
    }
}
