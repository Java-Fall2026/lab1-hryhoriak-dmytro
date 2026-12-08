package ua.clinic.storage;

import ua.clinic.exception.UnsupportedFormatException;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public enum DataFormat {
    JSON(".json"),
    YAML(".yaml", ".yml");

    private final List<String> extensions;

    DataFormat(String... extensions) {
        this.extensions = List.of(extensions);
    }

    public static DataFormat fromPath(Path file) throws UnsupportedFormatException {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(format -> format.extensions.stream().anyMatch(name::endsWith))
                .findFirst()
                .orElseThrow(() -> new UnsupportedFormatException("Unsupported file extension: " + name));
    }
}