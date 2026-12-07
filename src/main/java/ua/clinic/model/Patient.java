package ua.clinic.model;

import ua.clinic.util.ClinicUtils;

import java.time.LocalDate;
import java.util.Comparator;

public record Patient(String nationalId, String fullName, LocalDate birthDate) implements Comparable<Patient> {

    private static final Comparator<Patient> NATURAL_ORDER = Comparator
            .comparing(Patient::fullName)
            .thenComparing(Patient::nationalId)
            .thenComparing(Patient::birthDate);

    public Patient {
        nationalId = ClinicUtils.formatString(nationalId);
        fullName = ClinicUtils.formatString(fullName);
        ClinicUtils.validatePatient(nationalId, fullName, birthDate);
    }

    @Override
    public int compareTo(Patient other) {
        return NATURAL_ORDER.compare(this, other);
    }
}