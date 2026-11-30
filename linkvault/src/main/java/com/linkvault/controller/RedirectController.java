package com.linkvault.controller;
import com.linkvault.exception.UrlNotFoundException;
import com.linkvault.service.UrlService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.io.IOException;
@Controller
public class RedirectController {
    private final UrlService service;
    public RedirectController(UrlService service) { this.service = service; }
    @GetMapping({"/{shortCode:[a-zA-Z0-9_-]{3,30}}", "/api/v1/{shortCode:[a-zA-Z0-9_-]{3,30}}"})
    public void redirect(@PathVariable String shortCode, HttpServletResponse response) throws IOException {
        try {
            response.setStatus(HttpServletResponse.SC_FOUND);
            response.setHeader("Location", service.resolveAndTrack(shortCode));
        }
        catch (UrlNotFoundException ex) { response.sendError(404, "This LinkVault link does not exist."); }
    }
}
