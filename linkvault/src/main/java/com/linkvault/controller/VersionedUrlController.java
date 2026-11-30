package com.linkvault.controller;

import com.linkvault.dto.CreateUrlRequest;
import com.linkvault.dto.ShortenUrlRequest;
import com.linkvault.exception.DuplicateAliasException;
import com.linkvault.model.UrlRecord;
import com.linkvault.service.UrlCreationRateLimiter;
import com.linkvault.service.UrlService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/data")
public class VersionedUrlController {
    private final UrlService service;
    private final UrlCreationRateLimiter rateLimiter;

    public VersionedUrlController(UrlService service, UrlCreationRateLimiter rateLimiter) {
        this.service = service;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/shorten")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> shorten(
            @Valid @RequestBody ShortenUrlRequest request,
            HttpServletRequest servletRequest) {
        if (!rateLimiter.allow(servletRequest.getRemoteAddr())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS, "Too many URL creation requests. Try again shortly.");
        }

        CreateUrlRequest createRequest = new CreateUrlRequest();
        createRequest.setOriginalUrl(request.getLongUrl());
        UrlRecord record = service.create(createRequest);
        String shortUrl = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/{shortCode}")
                .buildAndExpand(record.getShortCode())
                .toUriString();
        return Map.of("shortUrl", shortUrl);
    }

    @ExceptionHandler({IllegalArgumentException.class, DuplicateAliasException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> badRequest(RuntimeException exception) {
        return Map.of("message", exception.getMessage());
    }
}
