package ua.clinic.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import ua.clinic.util.ClinicUtils;
import ua.clinic.validation.CancelledAppointmentIsFree;

import java.util.Comparator;

@CancelledAppointmentIsFree
public record MedicalRecord(
        @NotBlank(message = "Номер запису обов'язковий")
        @Pattern(regexp = "REC-\\d+", message = "Номер запису має вигляд REC-<число>")
        String recordId,

        @NotNull(message = "Прийом обов'язковий")
        Appointment appointment,

        @NotBlank(message = "Діагноз обов'язковий")
        @Size(min = 3, max = 200, message = "Діагноз має містити від 3 до 200 символів")
        String diagnosis,

        @PositiveOrZero(message = "Вартість лікування не може бути від'ємною")
        double treatmentCost
) implements Comparable<MedicalRecord> {

    private static final Comparator<Appointment> APPOINTMENT_ORDER = Comparator
            .comparing(Appointment::getAppointmentDate)
            .thenComparing(Appointment::getStartTime)
            .thenComparing(Appointment::getPatient)
            .thenComparing(appointment -> appointment.getDoctor().licenseNumber())
            .thenComparing(appointment -> appointment.getDoctor().name())
            .thenComparing(appointment -> appointment.getDoctor().specialization());

    private static final Comparator<MedicalRecord> NATURAL_ORDER = Comparator
            .comparingDouble(MedicalRecord::treatmentCost)
            .thenComparing(MedicalRecord::recordId)
            .thenComparing(MedicalRecord::diagnosis)
            .thenComparing(MedicalRecord::appointment, APPOINTMENT_ORDER);

    public MedicalRecord {
        recordId = ClinicUtils.formatString(recordId);
        diagnosis = ClinicUtils.formatString(diagnosis);
    }

    @Override
    public int compareTo(MedicalRecord other) {
        return NATURAL_ORDER.compare(this, other);
    }
}