package com.linkvault.repository;

import com.linkvault.model.UrlRecord;
import java.util.List;
import java.util.Optional;

public interface UrlRepository {
    List<UrlRecord> findAll();
    Optional<UrlRecord> findByCode(String code);
    Optional<UrlRecord> findById(String id);
    default Optional<UrlRecord> findByOriginalUrl(String originalUrl) {
        return findAll().stream()
                .filter(record -> record.getOriginalUrl().equals(originalUrl))
                .findFirst();
    }
    long nextId();
    UrlRecord save(UrlRecord record);
    void deleteById(String id);
}
