package ua.clinic.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.clinic.exception.DuplicateIdentityException;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public class GenericRepository<T> {
    private static final Logger log = LoggerFactory.getLogger(GenericRepository.class);

    private final Class<T> type;
    private final IdentityExtractor<T> extractor;
    private final Map<String, T> items = new LinkedHashMap<>();

    public GenericRepository(Class<T> type, IdentityExtractor<T> extractor) {
        this.type = Objects.requireNonNull(type, "type");
        this.extractor = Objects.requireNonNull(extractor, "extractor");
    }

    public void add(T item) {
        String identity = identityOf(item);
        putOrThrow(identity, item);
        log.info("Added {} with identity '{}'", type.getSimpleName(), identity);
    }

    public boolean addIfAbsent(T item) {
        String identity = identityOf(item);
        if (items.containsKey(identity)) {
            log.warn("Skipped duplicate {} with identity '{}'", type.getSimpleName(), identity);
            return false;
        }
        items.put(identity, item);
        log.info("Added {} with identity '{}'", type.getSimpleName(), identity);
        return true;
    }

    public void addAll(Collection<? extends T> newItems) {
        Objects.requireNonNull(newItems, "newItems");
        for (T item : newItems) {
            putOrThrow(identityOf(item), item);
        }
        log.info("Added {} items of type {}", newItems.size(), type.getSimpleName());
    }

    public boolean removeByIdentity(String identity) {
        if (items.remove(identity) == null) {
            log.warn("No {} with identity '{}' to remove", type.getSimpleName(), identity);
            return false;
        }
        log.info("Removed {} with identity '{}'", type.getSimpleName(), identity);
        return true;
    }

    public Optional<T> findByIdentity(String identity) {
        return Optional.ofNullable(items.get(identity));
    }

    public List<T> findAll() {
        return List.copyOf(items.values());
    }

    public List<T> findAllSorted(Comparator<? super T> comparator) {
        Objects.requireNonNull(comparator, "comparator");
        return items.values().stream().sorted(comparator).toList();
    }

    public List<T> findAllSortedByIdentity(SortOrder order) {
        Objects.requireNonNull(order, "order");
        Comparator<String> byKey = switch (order) {
            case ASC -> Comparator.naturalOrder();
            case DESC -> Comparator.reverseOrder();
        };
        List<T> result = items.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(byKey))
                .map(Map.Entry::getValue)
                .toList();
        log.info("Sorted {} by identity {}: {} elements", type.getSimpleName(), order, result.size());
        return result;
    }

    public Stream<T> stream() {
        return items.values().stream();
    }

    public int size() {
        return items.size();
    }

    private void putOrThrow(String identity, T item) {
        if (items.containsKey(identity)) {
            log.error("Duplicate identity '{}' for type {}, item rejected", identity, type.getSimpleName());
            throw new DuplicateIdentityException(identity, type.getSimpleName());
        }
        items.put(identity, item);
    }

    private String identityOf(T item) {
        if (item == null) {
            log.error("Rejected null item for type {}", type.getSimpleName());
            throw new IllegalArgumentException("item must not be null");
        }
        String identity = extractor.identityOf(item);
        if (identity == null || identity.isBlank()) {
            log.error("Rejected {} with blank identity: '{}'", type.getSimpleName(), identity);
            throw new IllegalArgumentException(
                    "identity of " + type.getSimpleName() + " must not be blank, got: " + identity);
        }
        return identity;
    }
}