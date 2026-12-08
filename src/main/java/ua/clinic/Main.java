package ua.clinic;

import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.clinic.config.AppConfig;
import ua.clinic.model.MedicalRecord;
import ua.clinic.model.Patient;
import ua.clinic.repository.MedicalRecordRepository;
import ua.clinic.repository.PatientRepository;
import ua.clinic.storage.DataLoader;
import ua.clinic.storage.FileStorage;
import ua.clinic.storage.LoadResult;
import ua.clinic.validation.Validators;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws IOException {
        System.out.println("=== 1. Читання конфігурації ===");
        AppConfig config = AppConfig.fromClasspath();
        Path patientsFile = Path.of(config.getRequired("data.patients.file"));
        Path recordsFile = Path.of(config.getRequired("data.records.file"));
        Path brokenFile = Path.of(config.getRequired("data.broken.file"));
        Path outputFile = Path.of(config.getRequired("data.output.file"));
        System.out.println("Файл пацієнтів: " + patientsFile);
        System.out.println("Файл медичних записів: " + recordsFile);
        System.out.println("Файл із синтаксичною помилкою: " + brokenFile);
        System.out.println("Файл для збереження: " + outputFile);

        Validator validator = Validators.defaultValidator();
        FileStorage<Patient> patientStorage = new FileStorage<>(Patient.class);
        FileStorage<MedicalRecord> recordStorage = new FileStorage<>(MedicalRecord.class);
        PatientRepository patients = new PatientRepository();
        MedicalRecordRepository records = new MedicalRecordRepository();

        System.out.println("\n=== 2. Завантаження обох файлів з підсумком ===");
        DataLoader<Patient> patientLoader = new DataLoader<>(patientStorage, patients, validator);
        DataLoader<MedicalRecord> recordLoader = new DataLoader<>(recordStorage, records, validator);
        LoadResult patientsResult = patientLoader.load(patientsFile);
        LoadResult recordsResult = recordLoader.load(recordsFile);
        printSummary("Пацієнти (JSON)", patientsResult, patients.size());
        printSummary("Медичні записи (YAML)", recordsResult, records.size());

        System.out.println("\n=== 3. Відкинуті записи ===");
        printRejected("Пацієнти", patientsResult);
        printRejected("Медичні записи", recordsResult);

        System.out.println("\n=== 4. Спроба завантажити broken.json ===");
        PatientRepository scratch = new PatientRepository();
        LoadResult brokenResult = new DataLoader<>(patientStorage, scratch, validator).load(brokenFile);
        printSummary("broken.json", brokenResult, scratch.size());
        printRejected("broken.json", brokenResult);
        System.out.println("Програма продовжує роботу");

        System.out.println("\n=== 5. Зміна репозиторію і збереження в новий файл ===");
        patients.removeByIdentity("ID-2001");
        patients.add(new Patient("ID-2099", "Nina Honchar", LocalDate.of(1996, 3, 3)));
        try {
            patientStorage.save(outputFile, patients.findAll());
            System.out.println("Збережено пацієнтів: " + patients.size() + " у файл " + outputFile);
        } catch (IOException e) {
            log.error("Cannot save file {}: {}", outputFile, e.getMessage());
            System.out.println("Не вдалося зберегти файл " + outputFile);
        }

        System.out.println("\n=== 6. Повторне завантаження збереженого файлу ===");
        PatientRepository reloaded = new PatientRepository();
        LoadResult reloadedResult = new DataLoader<>(patientStorage, reloaded, validator).load(outputFile);
        printSummary("Збережений файл", reloadedResult, reloaded.size());
        System.out.println("Вміст збігається: " + patients.findAll().equals(reloaded.findAll()));

        System.out.println("\n=== 7. Логування ===");
        System.out.println("INFO: підсумки по файлах; WARN: відкинуті записи; ERROR: файл, який не вдалося прочитати. "
                + "Дивись консоль і logs/clinic.log");
    }

    private static void printSummary(String title, LoadResult result, int inRepository) {
        System.out.println(title + ": прочитано " + result.read() + ", додано " + result.added()
                + ", відкинуто " + result.rejected().size() + ", у репозиторії " + inRepository);
    }

    private static void printRejected(String title, LoadResult result) {
        System.out.println(title + ", відкинуті записи (" + result.rejected().size() + "):");
        result.rejected().forEach(rejection -> System.out.println("  "
                + (rejection.recordNumber() == 0 ? "файл" : "запис №" + rejection.recordNumber())
                + ": " + rejection.reason()));
    }
}