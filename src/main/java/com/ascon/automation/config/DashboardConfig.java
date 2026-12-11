package com.ascon.automation.config;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public final class DashboardConfig {

    private static final Properties PROPERTIES =
            new Properties();

    static {
        try (Reader reader = Files.newBufferedReader(
                Path.of("config", "dashboard.properties"),
                StandardCharsets.UTF_8)) {

            PROPERTIES.load(reader);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Unable to load Dashboard configuration", e
            );
        }
    }

    private DashboardConfig() {
    }

    public static String get(String key) {

        String value = PROPERTIES.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Missing Dashboard configuration: " + key
            );
        }

        return value.trim();
    }
}
