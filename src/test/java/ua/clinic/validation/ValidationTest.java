package ua.clinic.validation;

import jakarta.validation.ConstraintViolation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ua.clinic.model.Appointment;
import ua.clinic.model.AppointmentStatus;
import ua.clinic.model.Doctor;
import ua.clinic.model.DoctorSpecialization;
import ua.clinic.model.MedicalRecord;
import ua.clinic.model.Patient;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ValidationTest {

    static Stream<Arguments> invalidObjects() {
        LocalDate birthDate = LocalDate.of(1990, 5, 15);
        return Stream.of(
                Arguments.of(new Patient("", "Ivan Ivanov", birthDate), "nationalId"),
                Arguments.of(new Patient("12345", "Ivan Ivanov", birthDate), "nationalId"),
                Arguments.of(new Patient("ID-1", "Iv", birthDate), "fullName"),
                Arguments.of(new Patient("ID-1", "Ivan Ivanov", null), "birthDate"),
                Arguments.of(new Patient("ID-1", "Ivan Ivanov", LocalDate.now().plusDays(1)), "birthDate"),
                Arguments.of(newRecord("bad", AppointmentStatus.COMPLETED, "Flu", 10.0), "recordId"),
                Arguments.of(newRecord("REC-1", AppointmentStatus.COMPLETED, "A", 10.0), "diagnosis"),
                Arguments.of(newRecord("REC-1", AppointmentStatus.COMPLETED, "Flu", -1.0), "treatmentCost"),
                Arguments.of(new MedicalRecord("REC-1", null, "Flu", 10.0), "appointment")
        );
    }

    private static Appointment appointment(AppointmentStatus status) {
        Patient patient = new Patient("ID-1", "Ivan Ivanov", LocalDate.of(1990, 5, 15));
        Doctor doctor = new Doctor("LIC-1", "Dr. House", DoctorSpecialization.CARDIOLOGY);
        return new Appointment(patient, doctor, LocalDate.of(2026, 11, 2),
                LocalTime.of(9, 0), LocalTime.of(10, 0), status);
    }

    private static MedicalRecord newRecord(String id, AppointmentStatus status, String diagnosis, double cost) {
        return new MedicalRecord(id, appointment(status), diagnosis, cost);
    }

    private static <T> boolean hasViolationOn(Set<ConstraintViolation<T>> violations, String field) {
        return violations.stream().anyMatch(violation -> violation.getPropertyPath().toString().equals(field));
    }

    @ParameterizedTest(name = "[{index}] violation on {1}")
    @MethodSource("invalidObjects")
    @DisplayName("Each standard annotation catches an invalid value on the expected field")
    void standardAnnotations_catchInvalidValue(Object bean, String field) {
        Set<ConstraintViolation<Object>> violations = Validators.defaultValidator().validate(bean);

        assertTrue(hasViolationOn(violations, field), "expected a violation on " + field);
    }

    @Test
    @DisplayName("Valid objects have no violations")
    void validObjects_haveNoViolations() {
        Patient patient = new Patient("ID-1", "Ivan Ivanov", LocalDate.of(1990, 5, 15));
        MedicalRecord record = newRecord("REC-1", AppointmentStatus.COMPLETED, "Flu", 120.0);

        assertAll(
                () -> assertTrue(Validators.defaultValidator().validate(patient).isEmpty()),
                () -> assertTrue(Validators.defaultValidator().validate(record).isEmpty())
        );
    }

    @Test
    @DisplayName("Custom constraint: a cancelled appointment with a cost is invalid")
    void customConstraint_cancelledWithCost_isInvalid() {
        MedicalRecord record = newRecord("REC-1", AppointmentStatus.CANCELLED, "Flu", 100.0);

        Set<ConstraintViolation<MedicalRecord>> violations = Validators.defaultValidator().validate(record);

        assertAll(
                () -> assertEquals(1, violations.size()),
                () -> assertTrue(hasViolationOn(violations, "treatmentCost"))
        );
    }

    @Test
    @DisplayName("Custom constraint: a cancelled appointment with zero cost and a completed one with a cost are valid")
    void customConstraint_validCombinations_pass() {
        MedicalRecord cancelledFree = newRecord("REC-1", AppointmentStatus.CANCELLED, "Flu", 0.0);
        MedicalRecord completedPaid = newRecord("REC-2", AppointmentStatus.COMPLETED, "Flu", 100.0);

        assertAll(
                () -> assertTrue(Validators.defaultValidator().validate(cancelledFree).isEmpty()),
                () -> assertTrue(Validators.defaultValidator().validate(completedPaid).isEmpty())
        );
    }

    @Test
    @DisplayName("describe lists every violated field")
    void describe_listsEveryViolatedField() {
        Patient patient = new Patient("bad id", " ", LocalDate.now().plusYears(1));

        String description = Validators.describe(Validators.defaultValidator().validate(patient));

        assertAll(
                () -> assertTrue(description.contains("nationalId")),
                () -> assertTrue(description.contains("fullName")),
                () -> assertTrue(description.contains("birthDate"))
        );
    }
}