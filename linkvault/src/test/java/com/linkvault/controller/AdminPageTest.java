package com.linkvault.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterAll;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = {
        "linkvault.storage=file",
        "linkvault.data-file=${java.io.tmpdir}/linkvault-admin-test-7a2d8d1c/urls.json"
})
@AutoConfigureMockMvc
class AdminPageTest {
    private static final Path TEST_DATA_FILE = Path.of(System.getProperty("java.io.tmpdir"),
            "linkvault-admin-test-7a2d8d1c", "urls.json");

    @Autowired
    private MockMvc mockMvc;

    @Test
    void showsStorageToolsAndKafkaDeactivated() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin"))
                .andExpect(content().string(containsString("Kafka")))
                .andExpect(content().string(containsString("Deactivated")))
                .andExpect(content().string(containsString("Local JSON file")));
    }

    @Test
    void createsVersionedBase62LinkAndRedirectsWithClickTracking() throws Exception {
        mockMvc.perform(post("/api/v1/data/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"longUrl\":\"https://example.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortUrl").value(endsWith("/0000001")));

        mockMvc.perform(get("/api/v1/0000001"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com"));

        mockMvc.perform(get("/api/urls"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].clickCount").value(1));
    }

    @AfterAll
    static void removeTestData() throws IOException {
        Files.deleteIfExists(TEST_DATA_FILE);
        Files.deleteIfExists(TEST_DATA_FILE.resolveSibling("urls.json.tmp"));
        Files.deleteIfExists(TEST_DATA_FILE.resolveSibling("urls.json.sequence"));
        Files.deleteIfExists(TEST_DATA_FILE.resolveSibling("urls.json.sequence.tmp"));
        Files.deleteIfExists(TEST_DATA_FILE.getParent());
    }
}
