package ua.clinic.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ua.clinic.util.ClinicUtils;

import java.time.LocalDate;
import java.util.Comparator;

public record Patient(
        @NotBlank(message = "Номер пацієнта обов'язковий")
        @Pattern(regexp = "ID-\\d+", message = "Номер пацієнта має вигляд ID-<число>")
        String nationalId,

        @NotBlank(message = "Ім'я пацієнта обов'язкове")
        @Size(min = 3, max = 100, message = "Ім'я пацієнта має містити від 3 до 100 символів")
        String fullName,

        @NotNull(message = "Дата народження обов'язкова")
        @Past(message = "Дата народження має бути в минулому")
        LocalDate birthDate
) implements Comparable<Patient> {

    private static final Comparator<Patient> NATURAL_ORDER = Comparator
            .comparing(Patient::fullName)
            .thenComparing(Patient::nationalId)
            .thenComparing(Patient::birthDate);

    public Patient {
        nationalId = ClinicUtils.formatString(nationalId);
        fullName = ClinicUtils.formatString(fullName);
    }

    @Override
    public int compareTo(Patient other) {
        return NATURAL_ORDER.compare(this, other);
    }
}