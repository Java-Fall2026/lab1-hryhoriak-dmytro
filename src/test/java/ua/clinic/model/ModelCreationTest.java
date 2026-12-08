package ua.clinic.model;

import jakarta.validation.ConstraintViolation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.clinic.validation.Validators;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ModelCreationTest {

    @Test
    @DisplayName("Patient is normalized on creation")
    void patient_isNormalizedOnCreation() {
        Patient patient = new Patient("  ID-1  ", "  Ivan   Ivanov ", LocalDate.of(1990, 5, 15));

        assertAll("patient fields",
                () -> assertEquals("ID-1", patient.nationalId()),
                () -> assertEquals("Ivan Ivanov", patient.fullName())
        );
    }

    @Test
    @DisplayName("Doctor keeps the given specialization")
    void doctor_keepsSpecialization() {
        Doctor doctor = new Doctor("LIC-1", "Dr. House", DoctorSpecialization.NEUROLOGY);

        assertEquals(DoctorSpecialization.NEUROLOGY, doctor.specialization());
    }

    @Test
    @DisplayName("Appointment is created with the given status")
    void appointment_isCreatedWithStatus() {
        Appointment appointment = newAppointment();

        assertEquals(AppointmentStatus.SCHEDULED, appointment.getStatus());
    }

    @Test
    @DisplayName("Status setter rejects null and keeps the old status")
    void setStatus_null_throwsAndKeepsStatus() {
        Appointment appointment = newAppointment();

        assertThrows(IllegalArgumentException.class, () -> appointment.setStatus(null));
        assertEquals(AppointmentStatus.SCHEDULED, appointment.getStatus());
    }

    @Test
    @DisplayName("Patient with a blank id is reported by the validator instead of throwing")
    void patient_blankId_isReportedByValidator() {
        Patient patient = new Patient(" ", "Ivan Ivanov", LocalDate.of(1990, 5, 15));

        Set<ConstraintViolation<Patient>> violations = Validators.defaultValidator().validate(patient);

        assertTrue(violations.stream()
                .anyMatch(violation -> violation.getPropertyPath().toString().equals("nationalId")));
    }

    private Appointment newAppointment() {
        Patient patient = new Patient("ID-1", "Ivan Ivanov", LocalDate.of(1990, 5, 15));
        Doctor doctor = new Doctor("LIC-1", "Dr. House", DoctorSpecialization.CARDIOLOGY);
        return new Appointment(patient, doctor, LocalDate.now(),
                LocalTime.of(10, 0), LocalTime.of(11, 0), AppointmentStatus.SCHEDULED);
    }
}
