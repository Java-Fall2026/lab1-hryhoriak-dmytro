package ua.clinic.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.clinic.model.Patient;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class PatientRepository extends GenericRepository<Patient> {
    private static final Logger log = LoggerFactory.getLogger(PatientRepository.class);

    public PatientRepository() {
        super(Patient.class, Patient::nationalId);
    }

    public List<Patient> findAllSortedNaturally() {
        List<Patient> result = findAllSorted(Comparator.naturalOrder());
        logSort("natural order (fullName, nationalId, birthDate)", result.size());
        return result;
    }

    public List<Patient> findAllSortedByBirthDate() {
        List<Patient> result = findAllSorted(Comparator
                .comparing(Patient::birthDate)
                .thenComparing(Patient::fullName)
                .thenComparing(Patient::nationalId));
        logSort("birthDate, fullName, nationalId", result.size());
        return result;
    }

    public List<Patient> findAllSortedYoungestFirst() {
        List<Patient> result = findAllSorted(Comparator
                .comparing(Patient::birthDate)
                .thenComparing(Patient::fullName)
                .reversed());
        logSort("birthDate descending, fullName descending", result.size());
        return result;
    }

    public List<Patient> findByNameContaining(String part) {
        Objects.requireNonNull(part, "part");
        String needle = part.toLowerCase(Locale.ROOT);
        List<Patient> result = stream()
                .filter(patient -> nameContains(patient, needle))
                .sorted()
                .toList();
        logSearch("fullName contains", result.size(), part);
        return result;
    }

    public List<Patient> findByBirthDateBetween(LocalDate from, LocalDate to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        List<Patient> result = stream()
                .filter(patient -> !patient.birthDate().isBefore(from) && !patient.birthDate().isAfter(to))
                .sorted(Comparator.comparing(Patient::birthDate).thenComparing(Patient::nationalId))
                .toList();
        logSearch("birthDate between (inclusive)", result.size(), from, to);
        return result;
    }

    public List<Patient> findByNameContainingBornBefore(String part, LocalDate date) {
        Objects.requireNonNull(part, "part");
        Objects.requireNonNull(date, "date");
        String needle = part.toLowerCase(Locale.ROOT);
        List<Patient> result = stream()
                .filter(patient -> nameContains(patient, needle) && patient.birthDate().isBefore(date))
                .sorted()
                .toList();
        logSearch("fullName contains and born before", result.size(), part, date);
        return result;
    }

    public Optional<Patient> findFirstByNamePrefix(String prefix) {
        Objects.requireNonNull(prefix, "prefix");
        String needle = prefix.toLowerCase(Locale.ROOT);
        Optional<Patient> result = stream()
                .filter(patient -> patient.fullName().toLowerCase(Locale.ROOT).startsWith(needle))
                .sorted()
                .findFirst();
        result.ifPresentOrElse(
                patient -> log.info("Search by fullName prefix [{}]: found {}", prefix, patient.nationalId()),
                () -> log.warn("Search by fullName prefix [{}]: nothing found", prefix));
        return result;
    }

    public List<Patient> findOldest(int count) {
        if (count < 0) {
            log.error("Rejected negative count: {}", count);
            throw new IllegalArgumentException("count must be >= 0, got: " + count);
        }
        List<Patient> result = stream()
                .sorted(Comparator.comparing(Patient::birthDate).thenComparing(Patient::nationalId))
                .limit(count)
                .toList();
        logSearch("oldest patients, limit", result.size(), count);
        return result;
    }

    public Map<Integer, List<Patient>> groupByBirthYear() {
        Map<Integer, List<Patient>> groups = stream()
                .collect(Collectors.groupingBy(
                        patient -> patient.birthDate().getYear(), TreeMap::new, Collectors.toList()));
        log.info("Grouped patients by birth year: {} groups", groups.size());
        return groups;
    }

    private static boolean nameContains(Patient patient, String needle) {
        return patient.fullName().toLowerCase(Locale.ROOT).contains(needle);
    }

    private static void logSort(String criterion, int count) {
        log.info("Sorted patients by {}: {} elements", criterion, count);
    }

    private static void logSearch(String criterion, int found, Object... arguments) {
        String shown = Arrays.toString(arguments);
        if (found == 0) {
            log.warn("Search by {} {}: nothing found", criterion, shown);
        } else {
            log.info("Search by {} {}: found {}", criterion, shown, found);
        }
    }
}