package com.ascon.automation.utils;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.core.ExecutionManager;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.sql.*;
import java.time.Instant;
import java.util.*;

public final class RunDiagnostics {
    private static final ObjectMapper JSON = new ObjectMapper();
    private record Asset(String testCaseId, String name, String serial) {}
    private static final Set<Asset> assets = new LinkedHashSet<>();
    private static Path runLogs;
    private static Path backendSource;
    private static BasicFileAttributes backendStart;

    private RunDiagnostics() {}

    public static synchronized void start() {
        assets.clear();
        backendSource = null;
        backendStart = null;
        runLogs = ExecutionManager.getExecutionDirectory().resolve("logs");
        String source = System.getenv("ASCON_DIAGNOSTICS_BACKEND_LOG");
        try {
            Files.createDirectories(runLogs.resolve("backend"));
            Files.createDirectories(runLogs.resolve("database"));
            if (source != null && !source.isBlank()) {
                backendSource = Path.of(source);
                backendStart = Files.readAttributes(backendSource, BasicFileAttributes.class);
                if (!backendStart.isRegularFile()) {
                    backendStart = null;
                }
            }
        } catch (IOException | InvalidPathException e) {
            System.err.println("[DIAGNOSTICS] Backend log source unavailable at start");
        }
        event("run.start", ExecutionManager.getExecutionId(), "");
    }

    public static synchronized void trackAsset(String testCaseId, String name, String serial) {
        assets.add(new Asset(testCaseId, name, serial));
    }

    public static synchronized void event(String type, String caseId, String state) {
        if (runLogs != null) {
            append(runLogs.resolve("execution.jsonl"),
                    Map.of("time", Instant.now().toString(), "event", type, "id", caseId, "status", state));
        }
    }

    public static synchronized void finish() {
        if (runLogs == null) return;
        try {
            backendEvidence();
            databaseEvidence();
            event("run.finish", ExecutionManager.getExecutionId(), "");
        } finally {
            assets.clear();
            runLogs = null;
        }
    }

    private static void backendEvidence() {
        Path output = runLogs.resolve("backend");
        String status = "NOT_CONFIGURED";
        if (backendSource != null) {
            status = "SOURCE_UNAVAILABLE";
            if (backendStart != null) {
                try {
                    BasicFileAttributes end = Files.readAttributes(backendSource, BasicFileAttributes.class);
                    boolean sameFile = end.size() >= backendStart.size()
                            && Objects.equals(backendStart.fileKey(), end.fileKey());
                    if (sameFile) {
                        try (InputStream input = Files.newInputStream(backendSource);
                             var capture = Files.newOutputStream(output.resolve("application.log"))) {
                            input.skipNBytes(backendStart.size());
                            long remaining = end.size() - backendStart.size();
                            byte[] buffer = new byte[8192];
                            while (remaining > 0) {
                                int count = input.read(buffer, 0, (int) Math.min(remaining, buffer.length));
                                if (count < 0) break;
                                capture.write(buffer, 0, count);
                                remaining -= count;
                            }
                            status = remaining == 0 ? "CAPTURED_RUN_WINDOW" : "PARTIAL_FILE_CHANGED";
                        }
                    } else {
                        status = "SOURCE_ROTATED_OR_TRUNCATED";
                    }
                } catch (IOException e) {
                    status = "CAPTURE_ERROR";
                }
            }
        }
        append(output.resolve("status.jsonl"), Map.of("status", status));
    }

    private static void databaseEvidence() {
        Path output = runLogs.resolve("database/asset-checks.jsonl");
        String url = System.getenv("ASCON_DIAGNOSTICS_DB_URL");
        String sql = ConfigManager.get("diagnostics.db.asset.lookup", "");
        if (url == null || url.isBlank() || sql.isBlank()) {
            append(output, Map.of("status", "NOT_CONFIGURED", "trackedAssets", assets.size()));
            return;
        }
        if (assets.isEmpty()) {
            append(output, Map.of("status", "NO_TRACKED_SUBMISSIONS"));
            return;
        }
        Properties credentials = new Properties();
        String username = System.getenv("ASCON_DIAGNOSTICS_DB_USER");
        String password = System.getenv("ASCON_DIAGNOSTICS_DB_PASSWORD");
        if (username != null) credentials.setProperty("user", username);
        if (password != null) credentials.setProperty("password", password);
        try (Connection connection = DriverManager.getConnection(url, credentials)) {
            connection.setReadOnly(true);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setQueryTimeout(10);
                statement.setMaxRows(2);
                for (Asset asset : assets) checkAsset(output, statement, asset);
            }
        } catch (SQLException e) {
            for (Asset asset : assets) recordAsset(output, asset, "QUERY_UNAVAILABLE", null);
        }
    }

    private static void checkAsset(Path output, PreparedStatement statement, Asset asset) {
        try {
            statement.setString(1, asset.name());
            statement.setString(2, asset.serial());
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    recordAsset(output, asset, "NOT_FOUND", null);
                } else {
                    String createdAt = rows.getString(1);
                    if (rows.next()) {
                        recordAsset(output, asset, "MULTIPLE_MATCHES", null);
                    } else {
                        recordAsset(output, asset, "FOUND", createdAt);
                    }
                }
            }
        } catch (SQLException e) {
            recordAsset(output, asset, "QUERY_ERROR", null);
        }
    }

    private static void recordAsset(Path output, Asset asset, String status, String createdAt) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("testCaseId", asset.testCaseId());
        result.put("assetName", asset.name());
        result.put("serialNumber", asset.serial());
        result.put("status", status);
        result.put("checkedAt", Instant.now().toString());
        result.put("createdAt", createdAt);
        append(output, result);
    }

    private static void append(Path file, Map<String, ?> row) {
        try {
            Files.writeString(file, JSON.writeValueAsString(row) + "\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("[DIAGNOSTICS] Could not write " + file.getFileName());
        }
    }
}
