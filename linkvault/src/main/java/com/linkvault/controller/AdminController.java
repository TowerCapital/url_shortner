package com.linkvault.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminController {
    private final String storageMode;
    private final boolean cacheEnabled;
    private final RedisConnectionFactory redisConnectionFactory;
    private final String redisHost;
    private final int redisPort;

    public AdminController(
            @Value("${linkvault.storage:file}") String storageMode,
            RedisConnectionFactory redisConnectionFactory,
            @Value("${linkvault.cache.enabled:false}") boolean cacheEnabled,
            @Value("${spring.data.redis.host:localhost}") String redisHost,
            @Value("${spring.data.redis.port:6379}") int redisPort) {
        this.storageMode = storageMode;
        this.cacheEnabled = cacheEnabled;
        this.redisConnectionFactory = redisConnectionFactory;
        this.redisHost = redisHost;
        this.redisPort = redisPort;
    }

    @GetMapping("/admin")
    public String admin(Model model) {
        boolean redisEnabled = "redis".equalsIgnoreCase(storageMode);
        boolean redisInUse = redisEnabled || cacheEnabled;
        String redisStatus = redisInUse ? "Unavailable" : "Not enabled";
        String redisDetails = redisInUse
                ? "Redis is configured for this app, but no connection is available at " + redisHost + ":" + redisPort + "."
                : "Enable Redis with the linkvault.storage=redis setting.";

        if (redisInUse) {
            try (RedisConnection connection = redisConnectionFactory.getConnection()) {
                if ("PONG".equalsIgnoreCase(connection.ping())) {
                    redisStatus = "Connected";
                    redisDetails = "Redis is connected at " + redisHost + ":" + redisPort
                            + (cacheEnabled && !redisEnabled ? " and is enabled as a lookup cache." : ".");
                }
            } catch (RedisConnectionFailureException e) {
                redisDetails = "Redis is enabled but cannot be reached at " + redisHost + ":" + redisPort
                        + ". Start Redis and reload this page.";
            }
        }

        model.addAttribute("storageMode", redisEnabled ? "Redis" : "Local JSON file");
        model.addAttribute("redisUsage", redisEnabled ? "URL store" : cacheEnabled ? "Lookup cache" : "Optional");
        model.addAttribute("redisStatus", redisStatus);
        model.addAttribute("redisDetails", redisDetails);
        return "admin";
    }
}
