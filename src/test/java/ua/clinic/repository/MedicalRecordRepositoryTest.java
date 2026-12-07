package ua.clinic.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.clinic.model.Appointment;
import ua.clinic.model.AppointmentStatus;
import ua.clinic.model.Doctor;
import ua.clinic.model.DoctorSpecialization;
import ua.clinic.model.MedicalRecord;
import ua.clinic.model.Patient;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MedicalRecordRepositoryTest {

    private final Patient patient = new Patient("ID-1", "Ivan Ivanov", LocalDate.of(1990, 5, 15));
    private final Doctor doctor = new Doctor("LIC-1", "Dr. House", DoctorSpecialization.CARDIOLOGY);
    private MedicalRecord r1;
    private MedicalRecord r2;
    private MedicalRecord r3;
    private MedicalRecord r4;
    private MedicalRecord r5;
    private MedicalRecordRepository repository;

    @BeforeEach
    void setUp() {
        r1 = record("REC-1", 9, "Flu", 120.00);
        r2 = record("REC-2", 10, "Flu", 120.50);
        r3 = record("REC-3", 11, "Migraine", 480.00);
        r4 = record("REC-4", 12, "Caries", 300.00);
        r5 = record("REC-5", 13, "Cough", 120.00);
        repository = new MedicalRecordRepository();
        repository.addAll(List.of(r1, r2, r3, r4, r5));
    }

    private MedicalRecord record(String id, int hour, String diagnosis, double cost) {
        Appointment appointment = new Appointment(patient, doctor, LocalDate.of(2030, 1, 10),
                LocalTime.of(hour, 0), LocalTime.of(hour + 1, 0), AppointmentStatus.SCHEDULED);
        return new MedicalRecord(id, appointment, diagnosis, cost);
    }

    @Test
    @DisplayName("Natural order sorts by cost and breaks ties by record id")
    void naturalOrder_sortsByCostThenId() {
        List<MedicalRecord> records = new ArrayList<>(List.of(r3, r1, r4, r2, r5));

        Collections.sort(records);

        assertEquals(List.of(r1, r5, r2, r4, r3), records);
        assertEquals(records, repository.findAllSortedNaturally());
    }

    @Test
    @DisplayName("Two costs that differ by less than one are ordered correctly")
    void naturalOrder_costsDifferingByLessThanOne_areOrderedCorrectly() {
        List<MedicalRecord> records = new ArrayList<>(List.of(r2, r1));

        Collections.sort(records);

        assertEquals(List.of(r1, r2), records);
    }

    @Test
    @DisplayName("Multi-level comparator by diagnosis breaks ties by cost")
    void sortedByDiagnosis_breaksTiesByCost() {
        assertEquals(List.of(r4, r5, r1, r2, r3), repository.findAllSortedByDiagnosis());
    }

    @Test
    @DisplayName("Most expensive first is the exact reverse of the natural order")
    void sortedMostExpensiveFirst_isReverseOfNaturalOrder() {
        List<MedicalRecord> reversedNatural = new ArrayList<>(repository.findAllSortedNaturally());
        Collections.reverse(reversedNatural);

        assertEquals(reversedNatural, repository.findAllSortedMostExpensiveFirst());
    }

    @Test
    @DisplayName("Cost range includes the bounds and excludes values outside")
    void findByTreatmentCostBetween_includesBoundsAndExcludesOutside() {
        assertEquals(List.of(r2, r4), repository.findByTreatmentCostBetween(120.5, 300.0));
        assertThrows(IllegalArgumentException.class, () -> repository.findByTreatmentCostBetween(10, 1));
    }

    @Test
    @DisplayName("Diagnosis search is case-insensitive")
    void findByDiagnosisContaining_ignoresCase() {
        assertEquals(List.of(r1, r2), repository.findByDiagnosisContaining("FLU"));
    }

    @Test
    @DisplayName("Two-condition search does not return objects that satisfy only one condition")
    void findByDiagnosisContainingAndCostAtLeast_requiresBothConditions() {
        List<MedicalRecord> result = repository.findByDiagnosisContainingAndCostAtLeast("flu", 120.5);

        assertEquals(List.of(r2), result);
        assertFalse(result.contains(r1));
        assertFalse(result.contains(r4));
    }

    @Test
    @DisplayName("findMostExpensive returns the requested number of records")
    void findMostExpensive_returnsTopRecords() {
        assertEquals(List.of(r3, r4), repository.findMostExpensive(2));
        assertTrue(repository.findMostExpensive(0).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> repository.findMostExpensive(-1));
    }

    @Test
    @DisplayName("findDistinctDiagnoses removes duplicates and sorts the result")
    void findDistinctDiagnoses_removesDuplicates() {
        assertEquals(List.of("Caries", "Cough", "Flu", "Migraine"), repository.findDistinctDiagnoses());
    }

    @Test
    @DisplayName("Average cost by diagnosis has the expected groups and values")
    void averageCostByDiagnosis_givesExpectedValues() {
        Map<String, Double> averages = repository.averageCostByDiagnosis();

        assertEquals(4, averages.size());
        assertEquals(120.25, averages.get("Flu"), 0.001);
    }

    @Test
    @DisplayName("Total treatment cost sums all records")
    void totalTreatmentCost_sumsAllRecords() {
        assertEquals(1140.5, repository.totalTreatmentCost(), 0.001);
    }

    @Test
    @DisplayName("Aggregation on an empty repository does not fail and gives meaningful values")
    void aggregation_emptyRepository_givesMeaningfulValues() {
        MedicalRecordRepository empty = new MedicalRecordRepository();

        assertAll(
                () -> assertEquals(0.0, empty.totalTreatmentCost(), 0.001),
                () -> assertTrue(empty.averageCostByDiagnosis().isEmpty()),
                () -> assertTrue(empty.findMostExpensive(3).isEmpty()),
                () -> assertTrue(empty.findDistinctDiagnoses().isEmpty())
        );
    }
}