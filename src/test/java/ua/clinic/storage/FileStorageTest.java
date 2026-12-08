package ua.clinic.storage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.clinic.exception.UnsupportedFormatException;
import ua.clinic.model.Appointment;
import ua.clinic.model.AppointmentStatus;
import ua.clinic.model.Doctor;
import ua.clinic.model.DoctorSpecialization;
import ua.clinic.model.MedicalRecord;
import ua.clinic.model.Patient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageTest {

    @TempDir
    Path tempDir;

    private final List<Patient> patients = List.of(
            new Patient("ID-1", "Ivan Ivanov", LocalDate.of(1990, 5, 15)),
            new Patient("ID-2", "Olena Shevchenko", LocalDate.of(1985, 11, 3)));

    @Test
    @DisplayName("JSON: save then load gives an equal list")
    void json_saveThenLoad_givesEqualList() throws IOException {
        FileStorage<Patient> storage = new FileStorage<>(Patient.class);
        Path file = tempDir.resolve("patients.json");

        storage.save(file, patients);

        assertEquals(patients, storage.load(file));
    }

    @Test
    @DisplayName("YAML: save then load gives an equal list, including the nested appointment")
    void yaml_saveThenLoad_givesEqualList() throws IOException {
        Patient patient = new Patient("ID-1", "Ivan Ivanov", LocalDate.of(1990, 5, 15));
        Doctor doctor = new Doctor("LIC-1", "Dr. House", DoctorSpecialization.CARDIOLOGY);
        Appointment appointment = new Appointment(patient, doctor, LocalDate.of(2026, 11, 2),
                LocalTime.of(9, 0), LocalTime.of(10, 0), AppointmentStatus.COMPLETED);
        List<MedicalRecord> records = List.of(new MedicalRecord("REC-1", appointment, "Flu", 120.5));
        FileStorage<MedicalRecord> storage = new FileStorage<>(MedicalRecord.class);
        Path file = tempDir.resolve("records.yaml");

        storage.save(file, records);

        assertEquals(records, storage.load(file));
    }

    @Test
    @DisplayName("The .yml extension is treated as YAML")
    void yml_extension_isTreatedAsYaml() throws IOException {
        FileStorage<Patient> storage = new FileStorage<>(Patient.class);
        Path file = tempDir.resolve("patients.yml");

        storage.save(file, patients);

        assertEquals(patients, storage.load(file));
    }

    @Test
    @DisplayName("Dates are written as ISO strings, not as arrays of numbers")
    void save_writesDatesAsIsoStrings() throws IOException {
        FileStorage<Patient> storage = new FileStorage<>(Patient.class);
        Path file = tempDir.resolve("patients.json");

        storage.save(file, patients);
        String content = Files.readString(file);

        assertAll(
                () -> assertTrue(content.contains("\"1990-05-15\"")),
                () -> assertFalse(content.contains("1990, 5"))
        );
    }

    @Test
    @DisplayName("Unknown file extension throws an exception on save and on load")
    void unknownExtension_throwsOnSaveAndLoad() throws IOException {
        FileStorage<Patient> storage = new FileStorage<>(Patient.class);
        Path target = tempDir.resolve("patients.txt");
        Files.writeString(target, "[]");

        assertAll(
                () -> assertThrows(UnsupportedFormatException.class, () -> storage.save(target, patients)),
                () -> assertThrows(UnsupportedFormatException.class, () -> storage.load(target))
        );
    }
}