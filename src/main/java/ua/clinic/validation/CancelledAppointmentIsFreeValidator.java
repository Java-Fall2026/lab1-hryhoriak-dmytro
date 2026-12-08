package ua.clinic.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import ua.clinic.model.AppointmentStatus;
import ua.clinic.model.MedicalRecord;

public class CancelledAppointmentIsFreeValidator
        implements ConstraintValidator<CancelledAppointmentIsFree, MedicalRecord> {

    @Override
    public boolean isValid(MedicalRecord record, ConstraintValidatorContext context) {
        if (record == null || record.appointment() == null) {
            return true;
        }
        boolean valid = record.appointment().getStatus() != AppointmentStatus.CANCELLED
                || record.treatmentCost() == 0;
        if (!valid) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("treatmentCost")
                    .addConstraintViolation();
        }
        return valid;
    }
}