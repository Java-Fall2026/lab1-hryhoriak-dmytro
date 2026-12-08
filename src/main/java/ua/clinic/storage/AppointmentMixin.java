package ua.clinic.storage;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import ua.clinic.model.AppointmentStatus;
import ua.clinic.model.Doctor;
import ua.clinic.model.Patient;

import java.time.LocalDate;
import java.time.LocalTime;

@JsonIgnoreProperties(value = "createdAt", ignoreUnknown = true)
abstract class AppointmentMixin {

    @JsonCreator
    AppointmentMixin(
            @JsonProperty("patient") Patient patient,
            @JsonProperty("doctor") Doctor doctor,
            @JsonProperty("appointmentDate") LocalDate appointmentDate,
            @JsonProperty("startTime") LocalTime startTime,
            @JsonProperty("endTime") LocalTime endTime,
            @JsonProperty("status") AppointmentStatus status) {
    }
}