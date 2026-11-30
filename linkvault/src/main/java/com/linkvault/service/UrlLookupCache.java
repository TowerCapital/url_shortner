package com.linkvault.service;

import com.linkvault.model.UrlRecord;

import java.util.Optional;

public interface UrlLookupCache {
    UrlLookupCache NO_OP = new UrlLookupCache() {
        @Override public Optional<UrlRecord> find(String code) { return Optional.empty(); }
        @Override public void put(UrlRecord record) { }
        @Override public void evict(String code) { }
    };

    Optional<UrlRecord> find(String code);
    void put(UrlRecord record);
    void evict(String code);

    static UrlLookupCache noOp() {
        return NO_OP;
    }
}
