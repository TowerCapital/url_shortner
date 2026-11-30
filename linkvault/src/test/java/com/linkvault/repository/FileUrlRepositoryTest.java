package com.linkvault.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FileUrlRepositoryTest {
    @TempDir
    Path tempDirectory;

    @Test
    void persistsSequenceAcrossRepositoryRestarts() {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        String dataFile = tempDirectory.resolve("urls.json").toString();

        FileUrlRepository firstRun = new FileUrlRepository(mapper, dataFile);
        firstRun.initialize();
        assertEquals(1, firstRun.nextId());

        FileUrlRepository restarted = new FileUrlRepository(mapper, dataFile);
        restarted.initialize();
        assertEquals(2, restarted.nextId());
    }
}
