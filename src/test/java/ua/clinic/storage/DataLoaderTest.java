package ua.clinic.storage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.clinic.model.Patient;
import ua.clinic.repository.PatientRepository;
import ua.clinic.validation.Validators;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DataLoaderTest {

    private static final String PATIENTS_JSON = """
            [
              {"nationalId": "ID-1", "fullName": "Ivan Ivanov", "birthDate": "1990-05-15"},
              {"nationalId": "ID-2", "fullName": "Olena Shevchenko", "birthDate": "1985-11-03"},
              {"nationalId": "bad", "fullName": "Petro Kovalenko", "birthDate": "1978-07-21"},
              {"nationalId": "ID-4", "fullName": "Yo", "birthDate": "1992-03-15"},
              {"nationalId": "ID-5", "fullName": "Sofia Moroz", "birthDate": "2999-01-01"},
              {"nationalId": "ID-1", "fullName": "Ivan Duplicate", "birthDate": "1990-05-15"}
            ]
            """;

    @TempDir
    Path tempDir;

    private final PatientRepository repository = new PatientRepository();
    private final DataLoader<Patient> loader = new DataLoader<Patient>(
            new FileStorage<Patient>(Patient.class), repository, Validators.defaultValidator());

    private Path write(String name, String content) throws IOException {
        Path file = tempDir.resolve(name);
        Files.writeString(file, content);
        return file;
    }

    @Test
    @DisplayName("Only valid records reach the repository and the rest are reported with their numbers")
    void load_invalidRecords_addsOnlyValidAndReportsRejected() throws IOException {
        LoadResult result = loader.load(write("patients.json", PATIENTS_JSON));

        assertAll(
                () -> assertEquals(6, result.read()),
                () -> assertEquals(2, result.added()),
                () -> assertEquals(2, repository.size()),
                () -> assertEquals(List.of(3, 4, 5, 6),
                        result.rejected().stream().map(Rejection::recordNumber).toList())
        );
    }

    @Test
    @DisplayName("A duplicate identity goes to the rejected list and does not throw")
    void load_duplicateIdentity_isRejectedNotThrown() throws IOException {
        LoadResult result = loader.load(write("patients.json", PATIENTS_JSON));

        Rejection duplicate = result.rejected().get(result.rejected().size() - 1);

        assertEquals(6, duplicate.recordNumber());
        assertEquals("duplicate identity", duplicate.reason());
    }

    @Test
    @DisplayName("All violations of one record are reported, not just the first")
    void load_reportsAllViolationsOfOneRecord() throws IOException {
        String json = "[{\"nationalId\": \"bad id\", \"fullName\": \" \", \"birthDate\": \"2999-01-01\"}]";

        LoadResult result = loader.load(write("one.json", json));
        String reason = result.rejected().get(0).reason();

        assertAll(
                () -> assertTrue(reason.contains("nationalId")),
                () -> assertTrue(reason.contains("fullName")),
                () -> assertTrue(reason.contains("birthDate"))
        );
    }

    @Test
    @DisplayName("A file with a syntax error does not crash the program")
    void load_syntaxError_isReportedNotThrown() throws IOException {
        Path file = write("broken.json", "[ {\"nationalId\": \"ID-1\" ");

        LoadResult result = assertDoesNotThrow(() -> loader.load(file));

        assertAll(
                () -> assertEquals(0, result.read()),
                () -> assertEquals(1, result.rejected().size()),
                () -> assertEquals(0, result.rejected().get(0).recordNumber()),
                () -> assertEquals(0, repository.size())
        );
    }

    @Test
    @DisplayName("A missing file does not crash the program")
    void load_missingFile_isReportedNotThrown() {
        Path file = tempDir.resolve("missing.json");

        LoadResult result = assertDoesNotThrow(() -> loader.load(file));

        assertEquals(1, result.rejected().size());
        assertEquals(0, repository.size());
    }

    @Test
    @DisplayName("A file with an unknown extension is reported and loading goes on with the next file")
    void load_unknownExtension_doesNotStopNextFile() throws IOException {
        Path unknown = write("patients.txt", "[]");
        Path valid = write("patients.json", PATIENTS_JSON);

        LoadResult first = loader.load(unknown);
        LoadResult second = loader.load(valid);

        assertAll(
                () -> assertEquals(1, first.rejected().size()),
                () -> assertEquals(2, second.added())
        );
    }
}