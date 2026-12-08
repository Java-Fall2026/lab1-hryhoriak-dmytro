package ua.clinic.io;

import jakarta.validation.ConstraintViolation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.clinic.exception.InvalidDataException;
import ua.clinic.model.Patient;
import ua.clinic.validation.Validators;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class PatientLoader {
    private static final Logger log = LoggerFactory.getLogger(PatientLoader.class);
    private static final int EXPECTED_COLUMNS = 3;

    private PatientLoader() {}

    public static Patient parseLine(String line, int lineNumber) throws InvalidDataException {
        if (line == null || line.isBlank()) {
            throw new InvalidDataException("Line " + lineNumber + ": line is empty");
        }

        String[] parts = line.split(",", -1);
        if (parts.length != EXPECTED_COLUMNS) {
            throw new InvalidDataException("Line " + lineNumber
                    + ": expected 'nationalId,fullName,birthDate', got: " + line);
        }

        try {
            LocalDate birthDate = LocalDate.parse(parts[2].trim());
            Patient patient = new Patient(parts[0], parts[1], birthDate);
            Set<ConstraintViolation<Patient>> violations = Validators.defaultValidator().validate(patient);
            if (!violations.isEmpty()) {
                throw new InvalidDataException("Line " + lineNumber + ": " + Validators.describe(violations));
            }
            return patient;
        } catch (DateTimeParseException | IllegalArgumentException e) {
            throw new InvalidDataException("Line " + lineNumber + ": " + e.getMessage(), e);
        }
    }

    public static List<Patient> load(Path path) throws IOException {
        List<Patient> patients = new ArrayList<>();
        int skipped = 0;
        log.info("Loading patients from {}", path);

        try (BufferedReader reader = Files.newBufferedReader(path)) {
            reader.readLine(); // skip the header row
            int lineNumber = 1;
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                try {
                    patients.add(parseLine(line, lineNumber));
                    log.info("Row {}: patient created", lineNumber);
                } catch (InvalidDataException e) {
                    skipped++;
                    log.warn("Skipping invalid row. {}", e.getMessage());
                }
            }
        } finally {
            log.info("Reading of {} ended: loaded={}, skipped={}", path, patients.size(), skipped);
        }
        return patients;
    }
}
