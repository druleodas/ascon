package com.ascon.automation.core;

import com.ascon.automation.config.ConfigManager;

import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Set;
import java.util.Locale;
import java.util.stream.Collectors;

public final class BrowserInfo {

    private static final Map<String, Set<String>> browsers =
            new TreeMap<>();

    private BrowserInfo() {
    }

    public static synchronized void record(
            String name, String version) {

        browsers.computeIfAbsent(
                name.toLowerCase(Locale.ROOT),
                key -> new TreeSet<>()
        ).add(version);
    }

    public static synchronized String getName() {

        if (browsers.isEmpty()) {
            return ConfigManager.get("browser", "");
        }

        return String.join(", ", browsers.keySet());
    }

    public static synchronized String getVersion() {

        if (browsers.isEmpty()) {
            String version = System.getProperty("browser.version", "").trim();
            if (version.isEmpty()) version = ConfigManager.get("browser.version", "");
            if (version.isEmpty()) version = ConfigManager.get("browserVersion", "");
            return version;
        }

        if (browsers.size() == 1) {
            return String.join(", ",
                    browsers.values().iterator().next());
        }

        return browsers.entrySet().stream()
                .map(entry -> entry.getKey() + ": "
                        + String.join(", ", entry.getValue()))
                .collect(Collectors.joining(" | "));
    }

    public static synchronized String getLabel() {

        if (browsers.size() > 1) {
            return getVersion();
        }

        return (getName() + " " + getVersion()).trim();
    }

    public static synchronized void reset() {
        browsers.clear();
    }
}
