package ua.clinic.repository;

import ua.clinic.model.Patient;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class SearchBenchmark {
    private static final int SIZE = 100_000;
    private static final int SEARCHES_PER_RUN = 100;
    private static final int WARMUP_RUNS = 5;
    private static final int MEASURED_RUNS = 15;

    private static long sink;

    private SearchBenchmark() {}

    public static void main(String[] args) {
        List<Patient> generated = new ArrayList<>(SIZE);
        for (int i = 0; i < SIZE; i++) {
            generated.add(new Patient("ID-" + i, "Patient " + i, LocalDate.of(1990, 1, 1)));
        }
        GenericRepository<Patient> repository = new GenericRepository<>(Patient.class, Patient::nationalId);
        repository.addAll(generated);

        List<Patient> list = repository.findAll();
        IdentityExtractor<Patient> extractor = Patient::nationalId;

        String[] names = {"first", "last", "missing"};
        String[] identities = {"ID-0", "ID-" + (SIZE - 1), "ID-missing"};

        System.out.println("Objects: " + SIZE + ", searches per run: " + SEARCHES_PER_RUN
                + ", measured runs: " + MEASURED_RUNS + " (median), time per one search in microseconds");
        System.out.println("| Scenario | Map (findByIdentity) | List (linear) | Ratio |");
        System.out.println("|---|---|---|---|");

        for (int i = 0; i < names.length; i++) {
            String identity = identities[i];
            double mapMicros = medianMicrosPerSearch(
                    () -> sink += repository.findByIdentity(identity).isPresent() ? 1 : 0);
            double listMicros = medianMicrosPerSearch(
                    () -> sink += linearSearch(list, identity, extractor).isPresent() ? 1 : 0);
            System.out.println(String.format(Locale.US, "| %s | %.3f | %.3f | %.1f |",
                    names[i], mapMicros, listMicros, listMicros / mapMicros));
        }
        System.out.println("sink = " + sink);
    }

    private static <E> Optional<E> linearSearch(
            List<E> items, String identity, IdentityExtractor<E> extractor) {
        for (E item : items) {
            if (identity.equals(extractor.identityOf(item))) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }

    private static double medianMicrosPerSearch(Runnable search) {
        for (int i = 0; i < WARMUP_RUNS; i++) {
            runBatch(search);
        }
        long[] times = new long[MEASURED_RUNS];
        for (int i = 0; i < MEASURED_RUNS; i++) {
            times[i] = runBatch(search);
        }
        Arrays.sort(times);
        return times[MEASURED_RUNS / 2] / 1000.0 / SEARCHES_PER_RUN;
    }

    private static long runBatch(Runnable search) {
        long start = System.nanoTime();
        for (int i = 0; i < SEARCHES_PER_RUN; i++) {
            search.run();
        }
        return System.nanoTime() - start;
    }
}