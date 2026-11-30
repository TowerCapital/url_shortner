package com.linkvault.service;

import com.linkvault.dto.CreateUrlRequest;
import com.linkvault.exception.DuplicateAliasException;
import com.linkvault.model.UrlRecord;
import com.linkvault.repository.UrlRepository;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class UrlServiceTest {
    @Test
    void createsCustomAliasAndNormalizesUrl() {
        UrlService service = new UrlService(new InMemoryRepository());
        CreateUrlRequest request = new CreateUrlRequest();
        request.setOriginalUrl("github.com"); request.setCustomAlias("github");
        UrlRecord record = service.create(request);
        assertEquals("github", record.getShortCode());
        assertEquals("https://github.com", record.getOriginalUrl());
    }
    @Test
    void rejectsDuplicateCustomAlias() {
        InMemoryRepository repository = new InMemoryRepository();
        UrlService service = new UrlService(repository);
        CreateUrlRequest first = new CreateUrlRequest(); first.setOriginalUrl("https://example.com"); first.setCustomAlias("custom");
        service.create(first);
        CreateUrlRequest second = new CreateUrlRequest(); second.setOriginalUrl("https://example.org"); second.setCustomAlias("custom");
        assertThrows(DuplicateAliasException.class, () -> service.create(second));
    }
    @Test
    void rejectsInvalidProtocolAndHost() {
        UrlService service = new UrlService(new InMemoryRepository());
        CreateUrlRequest request = new CreateUrlRequest(); request.setOriginalUrl("javascript:alert(1)"); request.setCustomAlias("");
        assertThrows(IllegalArgumentException.class, () -> service.create(request));
    }
    @Test
    void generatesSevenCharacterBase62CodeAndReusesExistingDestination() {
        InMemoryRepository repository = new InMemoryRepository();
        UrlService service = new UrlService(repository);
        CreateUrlRequest request = new CreateUrlRequest();
        request.setOriginalUrl("https://example.com");

        UrlRecord first = service.create(request);
        UrlRecord repeated = service.create(request);

        assertEquals("0000001", first.getShortCode());
        assertEquals(1, first.getNumericId());
        assertEquals(first.getId(), repeated.getId());
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void assignsSequenceIdToCustomAliasesToo() {
        UrlService service = new UrlService(new InMemoryRepository());
        CreateUrlRequest request = new CreateUrlRequest();
        request.setOriginalUrl("https://example.com");
        request.setCustomAlias("custom");

        UrlRecord record = service.create(request);

        assertEquals("custom", record.getShortCode());
        assertEquals(1, record.getNumericId());
    }

    private static class InMemoryRepository implements UrlRepository {
        private final List<UrlRecord> records = new ArrayList<>();
        private long sequence;
        public List<UrlRecord> findAll() { return new ArrayList<>(records); }
        public Optional<UrlRecord> findByCode(String code) { return records.stream().filter(r -> r.getShortCode().equalsIgnoreCase(code)).findFirst(); }
        public Optional<UrlRecord> findById(String id) { return records.stream().filter(r -> r.getId().equals(id)).findFirst(); }
        public long nextId() { return ++sequence; }
        public UrlRecord save(UrlRecord record) { records.removeIf(r -> r.getId().equals(record.getId())); records.add(record); return record; }
        public void deleteById(String id) { records.removeIf(r -> r.getId().equals(id)); }
    }
}
