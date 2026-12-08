package ua.clinic.storage;

import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.clinic.repository.GenericRepository;
import ua.clinic.validation.Validators;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class DataLoader<T> {
    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    private final FileStorage<T> storage;
    private final GenericRepository<T> repository;
    private final Validator validator;

    public DataLoader(FileStorage<T> storage, GenericRepository<T> repository, Validator validator) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.validator = Objects.requireNonNull(validator, "validator");
    }

    public LoadResult load(Path file) {
        List<T> items;
        try {
            items = storage.load(file);
        } catch (IOException e) {
            String reason = "file could not be read: " + e.getClass().getSimpleName() + ": " + firstLine(e.getMessage());
            log.error("File {} could not be read: {}", file, reason);
            return new LoadResult(0, 0, List.of(new Rejection(0, reason)));
        }

        List<Rejection> rejected = new ArrayList<>();
        int number = 0;
        int added = 0;
        for (T item : items) {
            number++;
            if (item == null) {
                rejected.add(new Rejection(number, "record is empty"));
                log.warn("File {}, record {} rejected: record is empty", file, number);
                continue;
            }
            String violations = Validators.describe(validator.validate(item));
            if (!violations.isEmpty()) {
                rejected.add(new Rejection(number, violations));
                log.warn("File {}, record {} rejected: {}", file, number, violations);
            } else if (repository.addIfAbsent(item)) {
                added++;
            } else {
                rejected.add(new Rejection(number, "duplicate identity"));
            }
        }
        log.info("File {}: read {}, added {}, rejected {}", file, items.size(), added, rejected.size());
        return new LoadResult(items.size(), added, rejected);
    }

    private static String firstLine(String message) {
        if (message == null) {
            return "no details";
        }
        int end = message.indexOf('\n');
        return (end < 0 ? message : message.substring(0, end)).strip();
    }
}