package ua.clinic;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.clinic.exception.DuplicateIdentityException;
import ua.clinic.model.Appointment;
import ua.clinic.model.AppointmentStatus;
import ua.clinic.model.Doctor;
import ua.clinic.model.DoctorSpecialization;
import ua.clinic.model.MedicalRecord;
import ua.clinic.model.Patient;
import ua.clinic.repository.MedicalRecordRepository;
import ua.clinic.repository.PatientRepository;
import ua.clinic.repository.SortOrder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        PatientRepository patients = new PatientRepository();
        MedicalRecordRepository records = new MedicalRecordRepository();

        Patient ivan = new Patient("ID-1001", "Ivan Ivanov", LocalDate.of(1990, 5, 15));
        Patient olena = new Patient("ID-1002", "Olena Shevchenko", LocalDate.of(1985, 11, 3));
        Patient petro = new Patient("ID-1003", "Petro Kovalenko", LocalDate.of(1978, 7, 21));
        Patient maria = new Patient("ID-1004", "Maria Bondar", LocalDate.of(1992, 3, 15));
        Patient ivanP = new Patient("ID-1005", "Ivan Petrenko", LocalDate.of(1990, 5, 15));
        Patient sofia = new Patient("ID-1006", "Sofia Moroz", LocalDate.of(2001, 9, 30));
        Doctor house = new Doctor("LIC-987", "Dr. House", DoctorSpecialization.CARDIOLOGY);
        Doctor wilson = new Doctor("LIC-654", "Dr. Wilson", DoctorSpecialization.NEUROLOGY);
        LocalDate day = LocalDate.of(2026, 11, 20);

        System.out.println("=== 1. Наповнення двох доменних репозиторіїв ===");
        patients.addAll(List.of(ivan, olena, petro, maria, ivanP, sofia));
        records.addAll(List.of(
                new MedicalRecord("REC-001", visit(ivan, house, day, 9), "Flu", 120.00),
                new MedicalRecord("REC-002", visit(olena, house, day, 10), "Flu", 120.50),
                new MedicalRecord("REC-003", visit(petro, wilson, day, 11), "Migraine", 480.00),
                new MedicalRecord("REC-004", visit(maria, house, day, 12), "Caries", 300.00),
                new MedicalRecord("REC-005", visit(sofia, wilson, day, 13), "Migraine", 520.25)));
        System.out.println("Пацієнтів: " + patients.size() + ", медичних записів: " + records.size());

        System.out.println("\n=== 2. Сортування: природний порядок і доменні критерії ===");
        print("Природний порядок пацієнтів", patients.findAllSortedNaturally());
        print("Пацієнти за датою народження й іменем", patients.findAllSortedByBirthDate());
        print("Від наймолодших (thenComparing + reversed)", patients.findAllSortedYoungestFirst());
        print("Записи в природному порядку (за вартістю)", records.findAllSortedNaturally());
        print("Записи за діагнозом і вартістю", records.findAllSortedByDiagnosis());
        print("Записи від найдорожчих", records.findAllSortedMostExpensiveFirst());

        System.out.println("\n=== 3. findAllSortedByIdentity в обидва боки ===");
        print("ASC", patients.findAllSortedByIdentity(SortOrder.ASC));
        print("DESC", patients.findAllSortedByIdentity(SortOrder.DESC));

        System.out.println("\n=== 4. TreeSet із компаратором, не узгодженим з equals ===");
        Comparator<Patient> byBirthDate = Comparator.comparing(Patient::birthDate);
        Set<Patient> treeSet = new TreeSet<>(byBirthDate);
        treeSet.add(ivan);
        boolean secondAdded = treeSet.add(ivanP);
        System.out.println("equals(ivan, ivanP): " + ivan.equals(ivanP));
        System.out.println("Компаратор за датою народження: " + byBirthDate.compare(ivan, ivanP));
        System.out.println("Другого додано: " + secondAdded + ", елементів у TreeSet: " + treeSet.size());

        System.out.println("\n=== 5. Пошук за різними критеріями ===");
        print("Ім'я містить 'ivan'", patients.findByNameContaining("ivan"));
        print("Народжені 1985-01-01..1990-12-31", patients.findByBirthDateBetween(
                LocalDate.of(1985, 1, 1), LocalDate.of(1990, 12, 31)));
        print("Ім'я містить 'ko' і народжені до 1990", patients.findByNameContainingBornBefore(
                "ko", LocalDate.of(1990, 1, 1)));
        print("Двоє найстарших", patients.findOldest(2));
        print("Діагноз містить 'migr'", records.findByDiagnosisContaining("migr"));
        print("Вартість 120.5..300", records.findByTreatmentCostBetween(120.5, 300));
        print("Flu і вартість від 120.5", records.findByDiagnosisContainingAndCostAtLeast("flu", 120.5));
        print("Два найдорожчі записи", records.findMostExpensive(2));
        print("Унікальні діагнози", records.findDistinctDiagnoses());

        System.out.println("\n=== 6. Результат, якого немає ===");
        String missing = patients.findFirstByNamePrefix("Zzz").map(Patient::fullName).orElse("не знайдено");
        System.out.println("orElse: " + missing);
        patients.findFirstByNamePrefix("Ol").ifPresentOrElse(
                patient -> System.out.println("ifPresentOrElse: знайдено " + patient.fullName()),
                () -> System.out.println("ifPresentOrElse: не знайдено"));
        try {
            patients.findFirstByNamePrefix("Zzz")
                    .orElseThrow(() -> new NoSuchElementException("Patient with prefix 'Zzz' not found"));
        } catch (NoSuchElementException e) {
            System.out.println("orElseThrow: " + e.getMessage());
        }
        print("Порожній список пошуку", patients.findByNameContaining("Zzz"));

        System.out.println("\n=== 7. Групування й агрегація ===");
        patients.groupByBirthYear().forEach((year, group) ->
                System.out.println(year + ": пацієнтів " + group.size()));
        records.averageCostByDiagnosis().forEach((diagnosis, average) ->
                System.out.println(diagnosis + ": середня вартість " + String.format(Locale.US, "%.2f", average)));
        System.out.println("Загальна вартість: " + String.format(Locale.US, "%.2f", records.totalTreatmentCost()));
        System.out.println("Загальна вартість порожнього репозиторію: "
                + new MedicalRecordRepository().totalTreatmentCost());

        System.out.println("\n=== 8. Спроба пройти стрім двічі ===");
        Stream<Patient> stream = patients.stream();
        System.out.println("Перший прохід, елементів: " + stream.count());
        try {
            System.out.println("Другий прохід, елементів: " + stream.count());
        } catch (IllegalStateException e) {
            log.warn("Stream reuse failed: {}", e.getMessage());
            System.out.println("Повторне використання стріму: " + e.getMessage());
        }

        System.out.println("\n=== 9. Логування ===");
        try {
            patients.add(ivan);
        } catch (DuplicateIdentityException e) {
            System.out.println("Дублікат відхилено: " + e.getMessage());
        }
        System.out.println("INFO: успішні сортування й пошуки; WARN: порожній результат; "
                + "ERROR: відхилений дублікат. Дивись консоль і logs/clinic.log");
    }

    private static Appointment visit(Patient patient, Doctor doctor, LocalDate day, int hour) {
        return new Appointment(patient, doctor, day,
                LocalTime.of(hour, 0), LocalTime.of(hour + 1, 0), AppointmentStatus.SCHEDULED);
    }

    private static void print(String title, Collection<?> items) {
        System.out.println(title + " (" + items.size() + "):");
        items.forEach(item -> System.out.println("  " + item));
    }
}