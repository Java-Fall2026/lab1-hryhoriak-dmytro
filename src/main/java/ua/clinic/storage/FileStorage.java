package ua.clinic.storage;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.clinic.exception.UnsupportedFormatException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class FileStorage<T> {
    private static final Logger log = LoggerFactory.getLogger(FileStorage.class);

    private final Class<T> type;
    private final Map<DataFormat, ObjectMapper> mappers = new EnumMap<>(DataFormat.class);

    public FileStorage(Class<T> type) {
        this.type = Objects.requireNonNull(type, "type");
    }

    public List<T> load(Path file) throws IOException {
        Objects.requireNonNull(file, "file");
        ObjectMapper mapper = mapperFor(file);
        JavaType listType = mapper.getTypeFactory().constructCollectionType(List.class, type);
        return mapper.readValue(file.toFile(), listType);
    }

    public void save(Path file, List<T> items) throws IOException {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(items, "items");
        ObjectMapper mapper = mapperFor(file);
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        mapper.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), items);
        log.info("Saved {} items to {}", items.size(), file);
    }

    private ObjectMapper mapperFor(Path file) throws UnsupportedFormatException {
        DataFormat format = DataFormat.fromPath(file);
        return mappers.computeIfAbsent(format, Mappers::create);
    }
}