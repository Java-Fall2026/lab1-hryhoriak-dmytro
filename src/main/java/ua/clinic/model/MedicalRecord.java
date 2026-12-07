package ua.clinic.model;

import ua.clinic.util.ClinicUtils;

import java.util.Comparator;

public record MedicalRecord(String recordId, Appointment appointment, String diagnosis, double treatmentCost)
        implements Comparable<MedicalRecord> {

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
        ClinicUtils.validateMedicalRecord(recordId, appointment, diagnosis, treatmentCost);
    }

    @Override
    public int compareTo(MedicalRecord other) {
        return NATURAL_ORDER.compare(this, other);
    }
}