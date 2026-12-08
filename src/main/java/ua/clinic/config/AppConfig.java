package ua.clinic.config;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Properties;

public final class AppConfig {
    private static final String RESOURCE = "/app.properties";

    private final Properties properties;

    public AppConfig(Properties properties) {
        this.properties = Objects.requireNonNull(properties, "properties");
    }

    public static AppConfig fromClasspath() throws IOException {
        try (InputStream input = AppConfig.class.getResourceAsStream(RESOURCE)) {
            if (input == null) {
                throw new FileNotFoundException("Resource not found: " + RESOURCE);
            }
            return fromStream(input);
        }
    }

    public static AppConfig fromFile(Path file) throws IOException {
        try (InputStream input = Files.newInputStream(file)) {
            return fromStream(input);
        }
    }

    public String getRequired(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required property: " + key);
        }
        return value.trim();
    }

    private static AppConfig fromStream(InputStream input) throws IOException {
        Properties properties = new Properties();
        properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));
        return new AppConfig(properties);
    }
}