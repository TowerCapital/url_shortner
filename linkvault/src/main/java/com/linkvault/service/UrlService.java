package com.linkvault.service;

import com.linkvault.dto.CreateUrlRequest;
import com.linkvault.exception.DuplicateAliasException;
import com.linkvault.exception.UrlNotFoundException;
import com.linkvault.model.UrlRecord;
import com.linkvault.repository.UrlRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.*;

@Service
public class UrlService {
    private final UrlRepository repository;
    private final UrlLookupCache cache;

    public UrlService(UrlRepository repository) {
        this(repository, UrlLookupCache.noOp());
    }

    @Autowired
    public UrlService(UrlRepository repository, ObjectProvider<UrlLookupCache> cacheProvider) {
        this(repository, cacheProvider.getIfAvailable(UrlLookupCache::noOp));
    }

    private UrlService(UrlRepository repository, UrlLookupCache cache) {
        this.repository = repository;
        this.cache = cache;
    }

    public List<UrlRecord> getAll() { return repository.findAll(); }
    public synchronized UrlRecord create(CreateUrlRequest request) {
        String destination = normalizeAndValidate(request.getOriginalUrl());
        String alias = request.getCustomAlias() == null ? "" : request.getCustomAlias().trim();
        long numericId;
        if (!alias.isBlank()) {
            if (!alias.matches("[a-zA-Z0-9_-]{3,30}")) throw new IllegalArgumentException("Alias must be 3–30 characters and use only letters, numbers, - or _");
            if (repository.findByCode(alias).isPresent()) throw new DuplicateAliasException("That custom alias is already in use");
            numericId = repository.nextId();
        } else {
            Optional<UrlRecord> existing = repository.findByOriginalUrl(destination);
            if (existing.isPresent()) return existing.get();
            do {
                numericId = repository.nextId();
                alias = Base62Codec.encodeFixedWidth(numericId);
            } while (repository.findByCode(alias).isPresent());
        }
        UrlRecord record = new UrlRecord(UUID.randomUUID().toString(), destination, alias);
        record.setNumericId(numericId);
        UrlRecord saved = repository.save(record);
        cache.put(saved);
        return saved;
    }
    public synchronized UrlRecord update(String id, String originalUrl) {
        UrlRecord record = repository.findById(id).orElseThrow(() -> new UrlNotFoundException("URL record not found"));
        record.setOriginalUrl(normalizeAndValidate(originalUrl));
        UrlRecord saved = repository.save(record);
        cache.put(saved);
        return saved;
    }
    public synchronized void delete(String id) {
        UrlRecord record = repository.findById(id).orElseThrow(() -> new UrlNotFoundException("URL record not found"));
        repository.deleteById(id);
        cache.evict(record.getShortCode());
    }
    public synchronized String resolveAndTrack(String code) {
        UrlRecord record = cache.find(code)
                .orElseGet(() -> repository.findByCode(code)
                        .orElseThrow(() -> new UrlNotFoundException("Short link not found")));
        record.registerClick();
        UrlRecord saved = repository.save(record);
        cache.put(saved);
        return record.getOriginalUrl();
    }
    private String normalizeAndValidate(String raw) {
        if (raw == null || raw.isBlank()) throw new IllegalArgumentException("Destination URL is required");
        String value = raw.trim();
        if (!value.matches("(?i)^https?://.*")) value = "https://" + value;
        try {
            URI uri = URI.create(value);
            if (uri.getHost() == null || !uri.getScheme().matches("https?")) throw new IllegalArgumentException();
        } catch (Exception e) { throw new IllegalArgumentException("Enter a valid http or https URL"); }
        return value;
    }
}
