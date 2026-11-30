package com.linkvault.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class CreateUrlRequest {
    @NotBlank(message = "Please enter a destination URL")
    private String originalUrl;
    @Pattern(regexp = "^$|^[a-zA-Z0-9_-]{3,30}$", message = "Alias must be 3–30 characters (letters, numbers, - or _)")
    private String customAlias = "";
    public String getOriginalUrl() { return originalUrl; }
    public void setOriginalUrl(String originalUrl) { this.originalUrl = originalUrl; }
    public String getCustomAlias() { return customAlias; }
    public void setCustomAlias(String customAlias) { this.customAlias = customAlias; }
}
