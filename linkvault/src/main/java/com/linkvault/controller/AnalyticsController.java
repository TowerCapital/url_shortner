package com.linkvault.controller;
import com.linkvault.service.AnalyticsService;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    private final AnalyticsService service;
    public AnalyticsController(AnalyticsService service) { this.service = service; }
    @GetMapping public Map<String, Object> overview() { return service.getOverview(); }
}
