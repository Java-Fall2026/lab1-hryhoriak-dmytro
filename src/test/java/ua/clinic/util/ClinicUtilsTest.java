package ua.clinic.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.clinic.model.Appointment;
import ua.clinic.model.AppointmentStatus;
import ua.clinic.model.Doctor;
import ua.clinic.model.DoctorSpecialization;
import ua.clinic.model.Patient;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class ClinicUtilsTest {

    @Test
    @DisplayName("Duration is the difference between end and start in minutes")
    void durationMinutes_returnsDifference() {
        Appointment appointment = newAppointment(LocalTime.of(10, 0), LocalTime.of(11, 30));

        assertEquals(90L, ClinicUtils.durationMinutes(appointment));
    }

    @Test
    @DisplayName("Patient age is counted in full years")
    void patientAge_returnsFullYears() {
        Patient patient = new Patient("ID-1", "Ivan Ivanov", LocalDate.now().minusYears(30));

        assertEquals(30, ClinicUtils.patientAge(patient));
    }

    @Test
    @DisplayName("Consultation price applies the specialization factor")
    void consultationPrice_appliesSpecializationFactor() {
        assertEquals(1000.0, ClinicUtils.consultationPrice(DoctorSpecialization.CARDIOLOGY, 500), 0.001);
    }

    @Test
    @DisplayName("Negative base price is rejected")
    void consultationPrice_negativeBasePrice_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> ClinicUtils.consultationPrice(DoctorSpecialization.DENTISTRY, -1));
    }

    private Appointment newAppointment(LocalTime start, LocalTime end) {
        Patient patient = new Patient("ID-1", "Ivan Ivanov", LocalDate.of(1990, 5, 15));
        Doctor doctor = new Doctor("LIC-1", "Dr. House", DoctorSpecialization.CARDIOLOGY);
        return new Appointment(patient, doctor, LocalDate.now(), start, end, AppointmentStatus.SCHEDULED);
    }
}