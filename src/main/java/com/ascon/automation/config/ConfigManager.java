package com.ascon.automation.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;

public final class ConfigManager {

    private static final String USERNAME = "ASCON_USERNAME";
    private static final String PASSWORD = "ASCON_PASSWORD";
    private static final Pattern ROOT_URL = Pattern.compile("(?i)^(https?://[^/?#]+)(?=[?#]|$)");
    private static final Pattern CREDENTIAL_ASSIGNMENT = Pattern.compile(
            "^\\s*(?:export\\s+)?(ASCON_USERNAME|ASCON_PASSWORD)\\s*=\\s*(.*)$");
    private static final Properties properties = new Properties();

    private static final String environment =
            System.getProperty("env", "local");
    private static final Path credentialFile = Path.of("environments", environment + ".env");

    private static final class Credentials {
        private static final Map<String, String> VALUES = loadCredentials();
    }

    static {

        Path configPath = Path.of(
                "environments",
                environment + ".properties");

        try (InputStream input =
                     Files.newInputStream(configPath)) {

            properties.load(input);

            System.out.println(
                    "[CONFIG] Environment: " + environment);

            System.out.println(
                    "[CONFIG] Loaded: " + configPath);

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Unable to load configuration: "
                            + configPath, e);
        }
    }

    private ConfigManager() {
    }

    public static String get(String key) {

        String value = properties.getProperty(key);

        if (value == null) {
            throw new IllegalArgumentException(
                    "Missing configuration: " + key);
        }

        return value.trim();
    }

    public static String get(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue).trim();
    }

    public static boolean getBoolean(
            String key, boolean defaultValue) {

        return Boolean.parseBoolean(
                get(key, String.valueOf(defaultValue)));
    }

    public static int getInt(
            String key, int defaultValue) {

        return Integer.parseInt(
                get(key, String.valueOf(defaultValue)));
    }

    public static String getEnvironment() {
        return environment;
    }

    public static String getBaseUrl() {
        return browserUrl(get("base.url"));
    }

    public static String getLoginSuccessUrl() {
        return browserUrl(get("login.success.url"));
    }

    private static String browserUrl(String value) {
        return ROOT_URL.matcher(value).replaceFirst("$1/");
    }

    public static String getUsername() {
        return requireCredential(USERNAME);
    }

    public static String getPassword() {
        return requireCredential(PASSWORD);
    }

    private static String credential(String key) {
        String value = System.getenv(key);
        return value != null && !value.isBlank() ? value : Credentials.VALUES.get(key);
    }

    private static String requireCredential(String key) {
        String value = credential(key);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Missing " + key + " for " + environment + ". Set it in " + credentialFile + ".");
        }

        return value;
    }

    public static String redactCredentials(String message) {
        for (String key : List.of(PASSWORD, USERNAME)) {
            String value = credential(key);
            if (value != null && !value.isBlank()) message = message.replace(value, "[redacted]");
        }
        return message;
    }

    private static Map<String, String> loadCredentials() {
        if (Files.notExists(credentialFile)) return Map.of();

        Map<String, String> values = new HashMap<>();
        try {
            for (String line : Files.readAllLines(credentialFile)) {
                var assignment = CREDENTIAL_ASSIGNMENT.matcher(line);
                if (assignment.matches()) {
                    String key = assignment.group(1);
                    values.put(key, credentialLiteral(key, assignment.group(2).strip()));
                }
            }
        } catch (IOException failure) {
            throw new IllegalStateException("Unable to read " + credentialFile, failure);
        }
        return Map.copyOf(values);
    }

    private static String credentialLiteral(String key, String text) {
        if (text.isEmpty()) return text;
        char quote = text.charAt(0);
        if (quote != '\'' && quote != '"') return text.split("\\s+#", 2)[0].stripTrailing();

        StringBuilder value = new StringBuilder();
        for (int index = 1; index < text.length(); index++) {
            char current = text.charAt(index);
            if (current == quote) {
                String suffix = text.substring(index + 1).strip();
                if (suffix.isEmpty() || suffix.startsWith("#")) return value.toString();
                break;
            }
            if (quote == '"' && current == '\\' && index + 1 < text.length()
                    && "\\\"$`".indexOf(text.charAt(index + 1)) >= 0) {
                current = text.charAt(++index);
            }
            value.append(current);
        }
        throw new IllegalStateException("Use one quoted literal for " + key + " in " + credentialFile + ".");
    }
}
