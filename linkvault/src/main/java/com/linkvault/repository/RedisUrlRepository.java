package com.linkvault.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.linkvault.model.UrlRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
@ConditionalOnProperty(name = "linkvault.storage", havingValue = "redis")
public class RedisUrlRepository implements UrlRepository {
    private static final String RECORD_KEY_PREFIX = "linkvault:urls:record:";
    private static final String RECORD_IDS_KEY = "linkvault:urls:ids";
    private static final String SEQUENCE_KEY = "linkvault:urls:sequence";

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    public RedisUrlRepository(StringRedisTemplate redis, ObjectMapper mapper) {
        this.redis = redis;
        this.mapper = mapper;
    }

    @Override
    public List<UrlRecord> findAll() {
        Set<String> ids = redis.opsForSet().members(RECORD_IDS_KEY);
        if (ids == null || ids.isEmpty()) return new ArrayList<>();

        List<UrlRecord> records = new ArrayList<>();
        for (String id : ids) findById(id).ifPresent(records::add);
        records.sort(Comparator.comparing(UrlRecord::getCreatedAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return records;
    }

    @Override
    public Optional<UrlRecord> findByCode(String code) {
        return findAll().stream()
                .filter(record -> record.getShortCode().equalsIgnoreCase(code))
                .findFirst();
    }

    @Override
    public Optional<UrlRecord> findById(String id) {
        String json = redis.opsForValue().get(recordKey(id));
        if (json == null) return Optional.empty();
        try {
            return Optional.of(mapper.readValue(json, UrlRecord.class));
        } catch (IOException e) {
            throw new IllegalStateException("Could not read URL record from Redis: " + id, e);
        }
    }

    @Override
    public long nextId() {
        Long id = redis.opsForValue().increment(SEQUENCE_KEY);
        if (id == null) throw new IllegalStateException("Redis did not return a URL ID");
        return id;
    }

    @Override
    public UrlRecord save(UrlRecord record) {
        try {
            redis.opsForValue().set(recordKey(record.getId()), mapper.writeValueAsString(record));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize URL record for Redis: " + record.getId(), e);
        }
        redis.opsForSet().add(RECORD_IDS_KEY, record.getId());
        return record;
    }

    @Override
    public void deleteById(String id) {
        redis.delete(recordKey(id));
        redis.opsForSet().remove(RECORD_IDS_KEY, id);
    }

    private String recordKey(String id) {
        return RECORD_KEY_PREFIX + id;
    }
}
