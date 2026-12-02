package ua.clinic;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.clinic.exception.DuplicateIdentityException;
import ua.clinic.io.PatientLoader;
import ua.clinic.model.Appointment;
import ua.clinic.model.AppointmentStatus;
import ua.clinic.model.Doctor;
import ua.clinic.model.DoctorSpecialization;
import ua.clinic.model.Patient;
import ua.clinic.repository.GenericRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        System.out.println("=== 1. Три репозиторії різних типів і пошук за identity ===");
        Patient ivan = new Patient("ID-1001", "Ivan Ivanov", LocalDate.of(1990, 5, 15));
        Patient olena = new Patient("ID-1002", "Olena Shevchenko", LocalDate.of(1985, 11, 3));
        Doctor house = new Doctor("LIC-987", "Dr. House", DoctorSpecialization.CARDIOLOGY);
        Appointment visit = new Appointment(ivan, house, LocalDate.now(),
                LocalTime.of(10, 0), LocalTime.of(11, 0), AppointmentStatus.SCHEDULED);

        GenericRepository<Patient> patients = new GenericRepository<>(Patient.class, Patient::nationalId);
        GenericRepository<Doctor> doctors = new GenericRepository<>(Doctor.class, Doctor::licenseNumber);
        GenericRepository<Appointment> appointments = new GenericRepository<>(Appointment.class,
                a -> a.getPatient().nationalId() + "|" + a.getDoctor().licenseNumber()
                        + "|" + a.getAppointmentDate() + "|" + a.getStartTime());

        patients.add(ivan);
        patients.add(olena);
        doctors.add(house);
        appointments.add(visit);

        System.out.println("Пацієнт ID-1001: "
                + patients.findByIdentity("ID-1001").map(Patient::fullName).orElse("не знайдено"));
        System.out.println("Пацієнт ID-9999: "
                + patients.findByIdentity("ID-9999").map(Patient::fullName).orElse("не знайдено"));
        System.out.println("Лікар LIC-987: "
                + doctors.findByIdentity("LIC-987").map(Doctor::name).orElse("не знайдено"));
        System.out.println("Лікар LIC-000: "
                + doctors.findByIdentity("LIC-000").map(Doctor::name).orElse("не знайдено"));
        System.out.println("Прийомів у репозиторії: " + appointments.size());

        System.out.println("\n=== 2. Наповнення репозиторію з CSV-файлу ===");
        GenericRepository<Patient> csvPatients = new GenericRepository<>(Patient.class, Patient::nationalId);
        try {
            int rejected = 0;
            for (Patient patient : PatientLoader.load(Path.of("data/patients.csv"))) {
                if (!csvPatients.addIfAbsent(patient)) {
                    rejected++;
                }
            }
            System.out.println("Додано: " + csvPatients.size() + ", відхилено дублікатів: " + rejected);
        } catch (IOException e) {
            log.warn("Cannot read file data/patients.csv: {}", e.toString());
            System.out.println("Не вдалося прочитати файл data/patients.csv");
        }

        System.out.println("\n=== 3. Дублікат: add і addIfAbsent ===");
        Patient duplicate = new Patient("ID-1001", "Another Name", LocalDate.of(2000, 1, 1));
        try {
            patients.add(duplicate);
        } catch (DuplicateIdentityException e) {
            System.out.println("add кинув виняток: " + e.getMessage());
        }
        System.out.println("addIfAbsent повернув: " + patients.addIfAbsent(duplicate));
        System.out.println("Розмір після обох спроб: " + patients.size());

        System.out.println("\n=== 4. Видалення наявного й відсутнього елемента ===");
        System.out.println("Видалено ID-1002: " + patients.removeByIdentity("ID-1002"));
        System.out.println("Видалено ID-1002 повторно: " + patients.removeByIdentity("ID-1002"));
        System.out.println("Лишилось: " + patients.findAll());

        System.out.println("\n=== 5. Логування ===");
        System.out.println("INFO, WARN та ERROR дивись у консолі та у файлі logs/clinic.log");
    }
}