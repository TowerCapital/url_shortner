package com.linkvault.controller;

import org.springframework.stereotype.Controller;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {
    private final String storageMode;

    public PageController(@Value("${linkvault.storage:file}") String storageMode) {
        this.storageMode = storageMode;
    }

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Model model) {
        model.addAttribute("storageMode", displayStorageMode());
        return "dashboard";
    }

    @GetMapping("/links")
    public String links(Model model) {
        model.addAttribute("storageMode", displayStorageMode());
        return "links";
    }

    private String displayStorageMode() {
        return "redis".equalsIgnoreCase(storageMode) ? "Redis" : "Local JSON";
    }
}
