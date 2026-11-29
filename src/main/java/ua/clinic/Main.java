package ua.clinic;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.clinic.exception.InvalidDataException;
import ua.clinic.io.PatientLoader;
import ua.clinic.model.Appointment;
import ua.clinic.model.AppointmentStatus;
import ua.clinic.model.Doctor;
import ua.clinic.model.DoctorSpecialization;
import ua.clinic.model.Patient;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        System.out.println("=== 1. Читання файлу з коректними та некоректними рядками ===");
        readPatients(Path.of("data/patients.csv"));

        System.out.println("\n=== 2. Спроба прочитати відсутній файл ===");
        readPatients(Path.of("data/missing.csv"));
        System.out.println("Програма продовжує роботу");

        System.out.println("\n=== 3. Власний виняток InvalidDataException ===");
        try {
            PatientLoader.parseLine("ID-1;Ivan", 99);
        } catch (InvalidDataException e) {
            System.out.println("Перехоплено: " + e.getMessage());
        }

        System.out.println("\n=== 4. Некоректне значення в сеттері ===");
        Patient patient = new Patient("ID-12345", "Ivan Ivanov", LocalDate.of(1990, 5, 15));
        Doctor doctor = new Doctor("LIC-987", "Dr. House", DoctorSpecialization.CARDIOLOGY);
        Appointment appointment = new Appointment(patient, doctor, LocalDate.now(),
                LocalTime.of(10, 0), LocalTime.of(11, 0), AppointmentStatus.SCHEDULED);
        System.out.println("Статус до: " + appointment.getStatus());
        try {
            appointment.setStatus(null);
        } catch (IllegalArgumentException e) {
            log.warn("Rejected invalid status: {}", e.getMessage());
            System.out.println("Помилка: " + e.getMessage());
        }
        System.out.println("Статус після: " + appointment.getStatus());

        System.out.println("\n=== 5. Логування ===");
        System.out.println("Рівні INFO, WARN та ERROR дивись у консолі та у файлі logs/clinic.log");
    }

    private static void readPatients(Path path) {
        try {
            List<Patient> patients = PatientLoader.load(path);
            System.out.println("Завантажено пацієнтів: " + patients.size());
            patients.forEach(System.out::println);
        } catch (IOException e) {
            log.error("Cannot read file {}: {}", path, e.toString());
            System.out.println("Не вдалося прочитати файл: " + path);
        }
    }
}