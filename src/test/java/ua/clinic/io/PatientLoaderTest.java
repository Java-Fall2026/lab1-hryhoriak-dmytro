package ua.clinic.io;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.clinic.exception.InvalidDataException;
import ua.clinic.model.Patient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PatientLoaderTest {

    @Test
    @DisplayName("Valid line is parsed into a normalized Patient")
    void parseLine_validLine_createsPatient() throws InvalidDataException {
        Patient patient = PatientLoader.parseLine(" ID-1 , Ivan Ivanov ,1990-05-15", 2);

        assertAll("patient fields",
                () -> assertEquals("ID-1", patient.nationalId()),
                () -> assertEquals("Ivan Ivanov", patient.fullName()),
                () -> assertEquals(LocalDate.of(1990, 5, 15), patient.birthDate())
        );
    }

    @Test
    @DisplayName("Wrong column count throws InvalidDataException with the line number")
    void parseLine_wrongColumnCount_throwsWithLineNumber() {
        InvalidDataException e = assertThrows(InvalidDataException.class,
                () -> PatientLoader.parseLine("ID-1,Ivan Ivanov", 4));

        assertTrue(e.getMessage().contains("Line 4"), "message should contain the line number");
    }

    @Test
    @DisplayName("Invalid date format throws InvalidDataException caused by DateTimeParseException")
    void parseLine_invalidDate_throws() {
        InvalidDataException e = assertThrows(InvalidDataException.class,
                () -> PatientLoader.parseLine("ID-1,Ivan Ivanov,15.05.1990", 5));

        assertInstanceOf(DateTimeParseException.class, e.getCause());
    }

    @Test
    @DisplayName("Blank national id throws InvalidDataException caused by a domain rule")
    void parseLine_blankNationalId_throws() {
        InvalidDataException e = assertThrows(InvalidDataException.class,
                () -> PatientLoader.parseLine(",Ivan Ivanov,1990-05-15", 6));

        assertInstanceOf(IllegalArgumentException.class, e.getCause());
    }

    @Test
    @DisplayName("Birth date in the future throws InvalidDataException")
    void parseLine_futureBirthDate_throws() {
        String line = "ID-1,Ivan Ivanov," + LocalDate.now().plusDays(1);

        assertThrows(InvalidDataException.class, () -> PatientLoader.parseLine(line, 7));
    }

    @Test
    @DisplayName("Invalid rows are skipped and reading continues")
    void load_fileWithInvalidRows_skipsThemAndKeepsReading(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("patients.csv");
        Files.write(file, List.of(
                "nationalId,fullName,birthDate",
                "ID-1,Ivan Ivanov,1990-05-15",
                "broken row",
                "ID-2,Olena Shevchenko,1985-11-03",
                "ID-3,Petro Kovalenko,not-a-date"));

        List<Patient> patients = PatientLoader.load(file);

        assertEquals(2, patients.size());
        assertEquals("ID-2", patients.get(1).nationalId());
    }

    @Test
    @DisplayName("Missing file throws NoSuchFileException")
    void load_missingFile_throwsNoSuchFileException(@TempDir Path tempDir) {
        Path missing = tempDir.resolve("does-not-exist.csv");

        assertThrows(NoSuchFileException.class, () -> PatientLoader.load(missing));
    }
}