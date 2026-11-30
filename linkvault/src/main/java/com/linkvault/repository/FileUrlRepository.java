package com.linkvault.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.linkvault.model.UrlRecord;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
@ConditionalOnProperty(name = "linkvault.storage", havingValue = "file", matchIfMissing = true)
public class FileUrlRepository implements UrlRepository {
    private final ObjectMapper mapper;
    private final Path dataFile;
    private final Path sequenceFile;
    private final Object lock = new Object();

    public FileUrlRepository(ObjectMapper mapper, @Value("${linkvault.data-file:./data/urls.json}") String dataFile) {
        this.mapper = mapper;
        this.dataFile = Path.of(dataFile).toAbsolutePath().normalize();
        this.sequenceFile = this.dataFile.resolveSibling(this.dataFile.getFileName() + ".sequence");
    }

    @PostConstruct
    public void initialize() {
        synchronized (lock) {
            try {
                Files.createDirectories(dataFile.getParent());
                if (Files.notExists(dataFile)) Files.writeString(dataFile, "[]");
                if (Files.notExists(sequenceFile)) {
                    long currentId = readAll().stream().mapToLong(UrlRecord::getNumericId).max().orElse(0);
                    writeSequence(currentId);
                } else {
                    readSequence();
                }
            } catch (IOException e) {
                throw new IllegalStateException("Unable to initialize URL data file: " + dataFile, e);
            }
        }
    }

    @Override public List<UrlRecord> findAll() { synchronized (lock) { return readAll(); } }
    @Override public Optional<UrlRecord> findByCode(String code) {
        return findAll().stream().filter(r -> r.getShortCode().equalsIgnoreCase(code)).findFirst();
    }
    @Override public Optional<UrlRecord> findById(String id) {
        return findAll().stream().filter(r -> r.getId().equals(id)).findFirst();
    }
    @Override public long nextId() {
        synchronized (lock) {
            try {
                long nextId = Math.addExact(readSequence(), 1);
                writeSequence(nextId);
                return nextId;
            } catch (IOException | ArithmeticException e) {
                throw new IllegalStateException("Unable to allocate the next URL ID from " + sequenceFile, e);
            }
        }
    }
    @Override public UrlRecord save(UrlRecord record) {
        synchronized (lock) {
            List<UrlRecord> records = readAll();
            int index = -1;
            for (int i = 0; i < records.size(); i++) if (records.get(i).getId().equals(record.getId())) { index = i; break; }
            if (index >= 0) records.set(index, record); else records.add(0, record);
            writeAll(records);
            return record;
        }
    }
    @Override public void deleteById(String id) {
        synchronized (lock) {
            List<UrlRecord> records = readAll();
            records.removeIf(r -> r.getId().equals(id));
            writeAll(records);
        }
    }
    private List<UrlRecord> readAll() {
        try {
            if (Files.notExists(dataFile)) return new ArrayList<>();
            List<UrlRecord> records = mapper.readValue(dataFile.toFile(), new TypeReference<>() {});
            return records == null ? new ArrayList<>() : records;
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + dataFile + ". Check that urls.json contains valid JSON.", e);
        }

        private long readSequence() throws IOException {
            try {
                return Long.parseLong(Files.readString(sequenceFile).trim());
            } catch (NumberFormatException e) {
                throw new IllegalStateException("Invalid URL sequence value in " + sequenceFile, e);
            }
        }

        private void writeSequence(long sequence) throws IOException {
            Path temp = sequenceFile.resolveSibling(sequenceFile.getFileName() + ".tmp");
            Files.writeString(temp, Long.toString(sequence));
            try {
                Files.move(temp, sequenceFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicMoveUnsupported) {
                Files.move(temp, sequenceFile, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }
    private void writeAll(List<UrlRecord> records) {
        Path temp = dataFile.resolveSibling(dataFile.getFileName() + ".tmp");
        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(temp.toFile(), records);
            try { Files.move(temp, dataFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (IOException atomicMoveUnsupported) { Files.move(temp, dataFile, StandardCopyOption.REPLACE_EXISTING); }
        } catch (IOException e) {
            try { Files.deleteIfExists(temp); } catch (IOException ignored) { }
            throw new IllegalStateException("Could not save URL data to " + dataFile, e);
        }
    }
}
