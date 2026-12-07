package ua.clinic.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.clinic.model.MedicalRecord;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class MedicalRecordRepository extends GenericRepository<MedicalRecord> {
    private static final Logger log = LoggerFactory.getLogger(MedicalRecordRepository.class);

    private static final Comparator<MedicalRecord> BY_DIAGNOSIS = Comparator
            .comparing(MedicalRecord::diagnosis)
            .thenComparingDouble(MedicalRecord::treatmentCost)
            .thenComparing(MedicalRecord::recordId);

    private static final Comparator<MedicalRecord> MOST_EXPENSIVE_FIRST = Comparator
            .comparingDouble(MedicalRecord::treatmentCost)
            .thenComparing(MedicalRecord::recordId)
            .reversed();

    public MedicalRecordRepository() {
        super(MedicalRecord.class, MedicalRecord::recordId);
    }

    public List<MedicalRecord> findAllSortedNaturally() {
        List<MedicalRecord> result = findAllSorted(Comparator.naturalOrder());
        logSort("natural order (treatmentCost, recordId, diagnosis, appointment)", result.size());
        return result;
    }

    public List<MedicalRecord> findAllSortedByDiagnosis() {
        List<MedicalRecord> result = findAllSorted(BY_DIAGNOSIS);
        logSort("diagnosis, treatmentCost, recordId", result.size());
        return result;
    }

    public List<MedicalRecord> findAllSortedMostExpensiveFirst() {
        List<MedicalRecord> result = findAllSorted(MOST_EXPENSIVE_FIRST);
        logSort("treatmentCost descending, recordId descending", result.size());
        return result;
    }

    public List<MedicalRecord> findByDiagnosisContaining(String part) {
        Objects.requireNonNull(part, "part");
        String needle = part.toLowerCase(Locale.ROOT);
        List<MedicalRecord> result = stream()
                .filter(record -> diagnosisContains(record, needle))
                .sorted()
                .toList();
        logSearch("diagnosis contains", result.size(), part);
        return result;
    }

    public List<MedicalRecord> findByTreatmentCostBetween(double min, double max) {
        if (min > max) {
            log.error("Rejected range: min {} is greater than max {}", min, max);
            throw new IllegalArgumentException("min must not exceed max, got: " + min + " > " + max);
        }
        List<MedicalRecord> result = stream()
                .filter(record -> record.treatmentCost() >= min && record.treatmentCost() <= max)
                .sorted()
                .toList();
        logSearch("treatmentCost between (inclusive)", result.size(), min, max);
        return result;
    }

    public List<MedicalRecord> findByDiagnosisContainingAndCostAtLeast(String part, double minCost) {
        Objects.requireNonNull(part, "part");
        String needle = part.toLowerCase(Locale.ROOT);
        List<MedicalRecord> result = stream()
                .filter(record -> diagnosisContains(record, needle) && record.treatmentCost() >= minCost)
                .sorted()
                .toList();
        logSearch("diagnosis contains and cost at least", result.size(), part, minCost);
        return result;
    }

    public List<MedicalRecord> findMostExpensive(int count) {
        if (count < 0) {
            log.error("Rejected negative count: {}", count);
            throw new IllegalArgumentException("count must be >= 0, got: " + count);
        }
        List<MedicalRecord> result = stream()
                .sorted(MOST_EXPENSIVE_FIRST)
                .limit(count)
                .toList();
        logSearch("most expensive records, limit", result.size(), count);
        return result;
    }

    public List<String> findDistinctDiagnoses() {
        List<String> result = stream()
                .map(MedicalRecord::diagnosis)
                .distinct()
                .sorted()
                .toList();
        logSearch("distinct diagnoses", result.size());
        return result;
    }

    public Map<String, Double> averageCostByDiagnosis() {
        Map<String, Double> averages = stream()
                .collect(Collectors.groupingBy(
                        MedicalRecord::diagnosis, TreeMap::new,
                        Collectors.averagingDouble(MedicalRecord::treatmentCost)));
        log.info("Average cost by diagnosis: {} groups", averages.size());
        return averages;
    }

    public double totalTreatmentCost() {
        double total = stream()
                .map(MedicalRecord::treatmentCost)
                .reduce(0.0, Double::sum);
        log.info("Total treatment cost of {} records: {}", size(), total);
        return total;
    }

    private static boolean diagnosisContains(MedicalRecord record, String needle) {
        return record.diagnosis().toLowerCase(Locale.ROOT).contains(needle);
    }

    private static void logSort(String criterion, int count) {
        log.info("Sorted medical records by {}: {} elements", criterion, count);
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