package com.ascon.automation.config;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public final class NavigationConfig {

    private static final Properties PROPERTIES =
            new Properties();

    private static final Path CONFIG_FILE =
            Path.of("config", "navigation.properties");

    static {

        try (Reader reader = Files.newBufferedReader(
                CONFIG_FILE, StandardCharsets.UTF_8)) {

            PROPERTIES.load(reader);

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Unable to load navigation configuration: "
                    + CONFIG_FILE, e
            );
        }
    }

    private NavigationConfig() {
    }

    public static String get(String key) {

        String value = PROPERTIES.getProperty(key);

        if (value == null || value.isBlank()) {

            throw new IllegalArgumentException(
                    "Missing navigation configuration: " + key
            );
        }

        return value.trim();
    }
}
