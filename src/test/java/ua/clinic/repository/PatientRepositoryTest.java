package ua.clinic.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.clinic.model.Patient;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class PatientRepositoryTest {

    private final Patient ivan = new Patient("ID-1", "Ivan Ivanov", LocalDate.of(1990, 5, 15));
    private final Patient olena = new Patient("ID-2", "Olena Shevchenko", LocalDate.of(1985, 11, 3));
    private final Patient petro = new Patient("ID-3", "Petro Kovalenko", LocalDate.of(1978, 7, 21));
    private final Patient ivanP = new Patient("ID-4", "Ivan Petrenko", LocalDate.of(1990, 5, 15));
    private PatientRepository repository;

    @BeforeEach
    void setUp() {
        repository = new PatientRepository();
        repository.addAll(List.of(ivan, olena, petro, ivanP));
    }

    @Test
    @DisplayName("Collections.sort gives the expected natural order")
    void naturalOrder_collectionsSort_givesExpectedOrder() {
        List<Patient> patients = new ArrayList<>(List.of(petro, ivanP, olena, ivan));

        Collections.sort(patients);

        assertEquals(List.of(ivan, ivanP, olena, petro), patients);
        assertEquals(patients, repository.findAllSortedNaturally());
    }

    @Test
    @DisplayName("compareTo is consistent with equals")
    void compareTo_isConsistentWithEquals() {
        Patient sameAsIvan = new Patient("ID-1", "Ivan Ivanov", LocalDate.of(1990, 5, 15));
        Patient sameNameOtherId = new Patient("ID-9", "Ivan Ivanov", LocalDate.of(1990, 5, 15));

        assertAll(
                () -> assertEquals(0, ivan.compareTo(sameAsIvan)),
                () -> assertEquals(ivan, sameAsIvan),
                () -> assertNotEquals(0, ivan.compareTo(sameNameOtherId)),
                () -> assertNotEquals(ivan, sameNameOtherId)
        );
    }

    @Test
    @DisplayName("Multi-level comparator orders elements with an equal first key by the second key")
    void sortedByBirthDate_equalFirstKey_orderedBySecondKey() {
        assertEquals(List.of(petro, olena, ivan, ivanP), repository.findAllSortedByBirthDate());
    }

    @Test
    @DisplayName("Youngest first reverses both keys")
    void sortedYoungestFirst_reversesBothKeys() {
        assertEquals(List.of(ivanP, ivan, olena, petro), repository.findAllSortedYoungestFirst());
    }

    @Test
    @DisplayName("findAllSortedByIdentity ASC and DESC give mutually reversed lists")
    void findAllSortedByIdentity_ascAndDesc_areMirrored() {
        List<Patient> asc = repository.findAllSortedByIdentity(SortOrder.ASC);
        List<Patient> desc = repository.findAllSortedByIdentity(SortOrder.DESC);
        List<Patient> reversedAsc = new ArrayList<>(asc);
        Collections.reverse(reversedAsc);

        assertEquals(List.of(ivan, olena, petro, ivanP), asc);
        assertEquals(reversedAsc, desc);
    }

    @Test
    @DisplayName("TreeSet with a comparator inconsistent with equals keeps only one of two different patients")
    void treeSet_inconsistentComparator_dropsSecondElement() {
        TreeSet<Patient> treeSet = new TreeSet<>(Comparator.comparing(Patient::birthDate));

        treeSet.add(ivan);
        boolean secondAdded = treeSet.add(ivanP);

        assertAll(
                () -> assertNotEquals(ivan, ivanP),
                () -> assertFalse(secondAdded),
                () -> assertEquals(1, treeSet.size()),
                () -> assertEquals(ivan, treeSet.first())
        );
    }

    @Test
    @DisplayName("Name search is case-insensitive and sorted")
    void findByNameContaining_findsMatchesIgnoringCase() {
        assertEquals(List.of(ivan, ivanP), repository.findByNameContaining("IVAN"));
    }

    @Test
    @DisplayName("Birth date range includes the bounds and excludes values outside")
    void findByBirthDateBetween_includesBoundsAndExcludesOutside() {
        List<Patient> inside = repository.findByBirthDateBetween(
                LocalDate.of(1985, 11, 3), LocalDate.of(1990, 5, 15));
        List<Patient> narrow = repository.findByBirthDateBetween(
                LocalDate.of(1980, 1, 1), LocalDate.of(1989, 12, 31));

        assertEquals(List.of(olena, ivan, ivanP), inside);
        assertEquals(List.of(olena), narrow);
    }

    @Test
    @DisplayName("Two-condition search does not return an object that satisfies only one condition")
    void findByNameContainingBornBefore_requiresBothConditions() {
        List<Patient> onlyNameMatches = repository.findByNameContainingBornBefore("ivan", LocalDate.of(1990, 1, 1));
        List<Patient> both = repository.findByNameContainingBornBefore("ko", LocalDate.of(1990, 1, 1));

        assertTrue(onlyNameMatches.isEmpty());
        assertEquals(List.of(olena, petro), both);
    }

    @Test
    @DisplayName("Search for one object returns an empty Optional when nothing matches")
    void findFirstByNamePrefix_noMatch_returnsEmptyOptional() {
        assertTrue(repository.findFirstByNamePrefix("Zzz").isEmpty());
        assertEquals(ivan, repository.findFirstByNamePrefix("iv").orElseThrow());
    }

    @Test
    @DisplayName("findOldest returns the requested number of oldest patients")
    void findOldest_returnsOldestFirst() {
        assertEquals(List.of(petro, olena), repository.findOldest(2));
        assertThrows(IllegalArgumentException.class, () -> repository.findOldest(-1));
    }

    @Test
    @DisplayName("groupByBirthYear gives the expected number of groups and group size")
    void groupByBirthYear_givesExpectedGroups() {
        Map<Integer, List<Patient>> groups = repository.groupByBirthYear();

        assertEquals(3, groups.size());
        assertEquals(2, groups.get(1990).size());
    }

    @Test
    @DisplayName("Grouping on an empty repository does not fail and gives an empty map")
    void groupByBirthYear_emptyRepository_returnsEmptyMap() {
        assertTrue(new PatientRepository().groupByBirthYear().isEmpty());
    }

    @Test
    @DisplayName("Reusing a consumed stream throws IllegalStateException")
    void stream_reuse_throwsIllegalStateException() {
        Stream<Patient> stream = repository.stream();
        stream.count();

        assertThrows(IllegalStateException.class, stream::count);
    }
}