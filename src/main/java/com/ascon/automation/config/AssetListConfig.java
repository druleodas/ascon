package com.ascon.automation.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public final class AssetListConfig {

    private static final Properties properties =
            new Properties();

    static {

        Path path = Path.of(
                "config", "asset-list.properties");

        try (var reader = Files.newBufferedReader(
                path, StandardCharsets.UTF_8)) {

            properties.load(reader);

            System.out.println(
                    "[CONFIG] Asset List configuration loaded");

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Unable to load Asset List configuration", e);
        }
    }

    private AssetListConfig() {
    }

    public static String get(String key) {

        String value = properties.getProperty(key);

        if (value == null || value.isBlank()) {

            throw new IllegalArgumentException(
                    "Missing Asset List configuration: " + key);
        }

        return value.trim();
    }
}
