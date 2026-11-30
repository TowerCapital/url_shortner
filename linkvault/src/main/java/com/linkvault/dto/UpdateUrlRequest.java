package com.linkvault.dto;

import jakarta.validation.constraints.NotBlank;
public class UpdateUrlRequest {
    @NotBlank(message = "Destination URL cannot be empty")
    private String originalUrl;
    public String getOriginalUrl() { return originalUrl; }
    public void setOriginalUrl(String originalUrl) { this.originalUrl = originalUrl; }
}
