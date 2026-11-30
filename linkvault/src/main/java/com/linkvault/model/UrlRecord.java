package com.linkvault.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class UrlRecord {
    private String id;
    private long numericId;
    private String originalUrl;
    private String shortCode;
    private long clickCount;
    private LocalDateTime createdAt;
    private LocalDateTime lastClickedAt;
    private List<LocalDateTime> clickHistory = new ArrayList<>();

    public UrlRecord() { }
    public UrlRecord(String id, String originalUrl, String shortCode) {
        this.id = id; this.originalUrl = originalUrl; this.shortCode = shortCode;
        this.createdAt = LocalDateTime.now(); this.clickHistory = new ArrayList<>();
    }
    public void registerClick() {
        clickCount++;
        lastClickedAt = LocalDateTime.now();
        if (clickHistory == null) clickHistory = new ArrayList<>();
        clickHistory.add(lastClickedAt);
    }
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public long getNumericId() { return numericId; }
    public void setNumericId(long numericId) { this.numericId = numericId; }
    public String getOriginalUrl() { return originalUrl; }
    public void setOriginalUrl(String originalUrl) { this.originalUrl = originalUrl; }
    public String getShortCode() { return shortCode; }
    public void setShortCode(String shortCode) { this.shortCode = shortCode; }
    public long getClickCount() { return clickCount; }
    public void setClickCount(long clickCount) { this.clickCount = clickCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getLastClickedAt() { return lastClickedAt; }
    public void setLastClickedAt(LocalDateTime lastClickedAt) { this.lastClickedAt = lastClickedAt; }
    public List<LocalDateTime> getClickHistory() { return clickHistory; }
    public void setClickHistory(List<LocalDateTime> clickHistory) { this.clickHistory = clickHistory; }
}
