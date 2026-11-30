package com.linkvault.controller;

import com.linkvault.dto.CreateUrlRequest;
import com.linkvault.dto.UpdateUrlRequest;
import com.linkvault.model.UrlRecord;
import com.linkvault.service.UrlService;
import com.linkvault.service.UrlCreationRateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/urls")
public class UrlController {
    private final UrlService service;
    private final UrlCreationRateLimiter rateLimiter;
    public UrlController(UrlService service, UrlCreationRateLimiter rateLimiter) {
        this.service = service;
        this.rateLimiter = rateLimiter;
    }
    @GetMapping public List<UrlRecord> all() { return service.getAll(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public UrlRecord create(@Valid @RequestBody CreateUrlRequest request, HttpServletRequest servletRequest) {
        if (!rateLimiter.allow(servletRequest.getRemoteAddr())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS, "Too many URL creation requests. Try again shortly.");
        }
        return service.create(request);
    }
    @PutMapping("/{id}") public UrlRecord update(@PathVariable String id, @Valid @RequestBody UpdateUrlRequest request) { return service.update(id, request.getOriginalUrl()); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable String id) { service.delete(id); }
    @ExceptionHandler({IllegalArgumentException.class, com.linkvault.exception.DuplicateAliasException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST) public Map<String, String> badRequest(RuntimeException ex) { return Map.of("message", ex.getMessage()); }
    @ExceptionHandler(com.linkvault.exception.UrlNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND) public Map<String, String> notFound(RuntimeException ex) { return Map.of("message", ex.getMessage()); }
}
