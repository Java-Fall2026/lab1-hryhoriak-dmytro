package ua.clinic.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.clinic.exception.DuplicateIdentityException;
import ua.clinic.model.Appointment;
import ua.clinic.model.AppointmentStatus;
import ua.clinic.model.Doctor;
import ua.clinic.model.DoctorSpecialization;
import ua.clinic.model.Patient;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class GenericRepositoryTest {

    private GenericRepository<Patient> patients;
    private Patient ivan;
    private Patient olena;

    @BeforeEach
    void setUp() {
        patients = new GenericRepository<>(Patient.class, Patient::nationalId);
        ivan = new Patient("ID-1", "Ivan Ivanov", LocalDate.of(1990, 5, 15));
        olena = new Patient("ID-2", "Olena Shevchenko", LocalDate.of(1985, 11, 3));
    }

    @Test
    @DisplayName("Added item is found by its identity")
    void add_thenFindByIdentity_returnsItem() {
        patients.add(ivan);

        assertEquals(Optional.of(ivan), patients.findByIdentity("ID-1"));
    }

    @Test
    @DisplayName("Unknown identity gives an empty Optional")
    void findByIdentity_absent_returnsEmptyOptional() {
        patients.add(ivan);

        assertTrue(patients.findByIdentity("ID-9").isEmpty());
    }

    @Test
    @DisplayName("Repeated add throws DuplicateIdentityException with identity and type name")
    void add_duplicateIdentity_throwsDuplicateIdentityException() {
        patients.add(ivan);
        Patient sameId = new Patient("ID-1", "Another Name", LocalDate.of(2000, 1, 1));

        DuplicateIdentityException e = assertThrows(DuplicateIdentityException.class, () -> patients.add(sameId));

        assertAll(
                () -> assertInstanceOf(IllegalStateException.class, e),
                () -> assertTrue(e.getMessage().contains("ID-1"), "message should contain the identity"),
                () -> assertTrue(e.getMessage().contains("Patient"), "message should contain the type name")
        );
    }

    @Test
    @DisplayName("addIfAbsent returns false for a duplicate and keeps the size")
    void addIfAbsent_duplicate_returnsFalseAndKeepsSize() {
        patients.add(ivan);
        Patient sameId = new Patient("ID-1", "Another Name", LocalDate.of(2000, 1, 1));

        assertFalse(patients.addIfAbsent(sameId));
        assertEquals(1, patients.size());
    }

    @Test
    @DisplayName("addIfAbsent returns true for a new item")
    void addIfAbsent_newItem_returnsTrue() {
        assertTrue(patients.addIfAbsent(ivan));
        assertEquals(1, patients.size());
    }

    @Test
    @DisplayName("removeByIdentity removes an existing item")
    void removeByIdentity_existing_returnsTrue() {
        patients.add(ivan);

        assertTrue(patients.removeByIdentity("ID-1"));
        assertEquals(0, patients.size());
    }

    @Test
    @DisplayName("removeByIdentity returns false for an absent item")
    void removeByIdentity_absent_returnsFalse() {
        patients.add(ivan);

        assertFalse(patients.removeByIdentity("ID-9"));
        assertEquals(1, patients.size());
    }

    @Test
    @DisplayName("Null item and blank identity are rejected with IllegalArgumentException")
    void add_nullItemOrBlankIdentity_throwsIllegalArgument() {
        GenericRepository<Patient> blankIdentity = new GenericRepository<>(Patient.class, p -> "  ");

        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> patients.add(null)),
                () -> assertThrows(IllegalArgumentException.class, () -> blankIdentity.add(ivan))
        );
    }

    @Test
    @DisplayName("Attempt to modify the result of findAll does not change the repository")
    void findAll_modificationAttempt_doesNotChangeRepository() {
        patients.add(ivan);
        List<Patient> result = patients.findAll();

        assertThrows(UnsupportedOperationException.class, () -> result.add(olena));
        assertEquals(1, patients.size());
    }

    @Test
    @DisplayName("addAll adds every item")
    void addAll_addsEveryItem() {
        patients.addAll(List.of(ivan, olena));

        assertEquals(List.of(ivan, olena), patients.findAll());
    }

    @Test
    @DisplayName("addAll throws on a duplicate identity")
    void addAll_withDuplicate_throws() {
        assertThrows(DuplicateIdentityException.class, () -> patients.addAll(List.of(ivan, ivan)));
    }

    @Test
    @DisplayName("The same class works with a different type (record Doctor)")
    void repository_worksWithDifferentType() {
        GenericRepository<Doctor> doctors = new GenericRepository<>(Doctor.class, Doctor::licenseNumber);
        Doctor house = new Doctor("LIC-1", "Dr. House", DoctorSpecialization.CARDIOLOGY);

        doctors.add(house);

        assertEquals(Optional.of(house), doctors.findByIdentity("LIC-1"));
    }

    @Test
    @DisplayName("Mutable class: changing a non-identity field does not break the lookup")
    void repository_worksWithMutableClass() {
        Doctor house = new Doctor("LIC-1", "Dr. House", DoctorSpecialization.CARDIOLOGY);
        Appointment visit = new Appointment(ivan, house, LocalDate.of(2030, 1, 10),
                LocalTime.of(10, 0), LocalTime.of(11, 0), AppointmentStatus.SCHEDULED);
        GenericRepository<Appointment> appointments = new GenericRepository<>(Appointment.class,
                a -> a.getPatient().nationalId() + "|" + a.getDoctor().licenseNumber()
                        + "|" + a.getAppointmentDate() + "|" + a.getStartTime());
        appointments.add(visit);

        visit.setStatus(AppointmentStatus.COMPLETED);

        assertTrue(appointments.findByIdentity("ID-1|LIC-1|2030-01-10|10:00").isPresent());
    }

    @Test
    @DisplayName("Null constructor arguments are rejected")
    void constructor_nullArguments_throwNullPointer() {
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> new GenericRepository<Patient>(null, Patient::nationalId)),
                () -> assertThrows(NullPointerException.class,
                        () -> new GenericRepository<Patient>(Patient.class, null))
        );
    }
}