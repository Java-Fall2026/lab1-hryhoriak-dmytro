package ua.clinic.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AppConfigTest {

    @TempDir
    Path tempDir;

    private AppConfig configWith(String content) throws IOException {
        Path file = tempDir.resolve("app.properties");
        Files.writeString(file, content);
        return AppConfig.fromFile(file);
    }

    @Test
    @DisplayName("An existing key returns its value")
    void getRequired_existingKey_returnsValue() throws IOException {
        AppConfig config = configWith("data.patients.file=data/patients.json\n");

        assertEquals("data/patients.json", config.getRequired("data.patients.file"));
    }

    @Test
    @DisplayName("A missing key throws an exception that names the key")
    void getRequired_missingKey_throwsExceptionWithKeyName() throws IOException {
        AppConfig config = configWith("data.patients.file=data/patients.json\n");

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> config.getRequired("data.records.file"));

        assertTrue(e.getMessage().contains("data.records.file"));
    }

    @Test
    @DisplayName("A blank value is treated as a missing key")
    void getRequired_blankValue_throwsExceptionWithKeyName() throws IOException {
        AppConfig config = configWith("data.records.file=   \n");

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> config.getRequired("data.records.file"));

        assertTrue(e.getMessage().contains("data.records.file"));
    }

    @Test
    @DisplayName("The real app.properties from the classpath defines the data paths")
    void fromClasspath_definesDataPaths() throws IOException {
        AppConfig config = AppConfig.fromClasspath();

        assertAll(
                () -> assertFalse(config.getRequired("data.patients.file").isBlank()),
                () -> assertFalse(config.getRequired("data.records.file").isBlank())
        );
    }
}