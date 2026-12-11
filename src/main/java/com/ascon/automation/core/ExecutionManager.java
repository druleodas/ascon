package com.ascon.automation.core;

import com.ascon.automation.config.ConfigManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public final class ExecutionManager {

    public static final String SKIP_REMAINING_REASON = "Skipped by the workspace operator";

    private static String executionId;
    private static Path executionDirectory;
    private static Path screenshotDirectory;
    private static LocalDateTime startTime;
    private static LocalDateTime endTime;

    private ExecutionManager() {
    }

    public static boolean shouldSkipRemaining() {
        String marker = System.getProperty("qa.studio.skipFile", "");
        return !marker.isBlank() && Files.isRegularFile(Path.of(marker));
    }

    public static synchronized void initialize() {

        startTime = LocalDateTime.now();
        endTime = null;

        executionId = startTime.format(
                DateTimeFormatter.ofPattern(
                        "yyyy-MM-dd_HH-mm-ss-SSS"))
                + "_" + UUID.randomUUID()
                        .toString().substring(0, 8);

        executionDirectory = Path.of(
                ConfigManager.get(
                        "report.directory", "reports"),
                executionId);

        screenshotDirectory =
                executionDirectory.resolve("screenshots");

        try {

            Files.createDirectories(executionDirectory);
            Files.createDirectories(screenshotDirectory);

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Unable to create execution directory", e);
        }

        ResultCollector.clear();

        System.out.println("========================================");
        System.out.println(" ASCON ZNMS - TEST EXECUTION");
        System.out.println("========================================");
        System.out.println("Execution ID : " + executionId);
        System.out.println("Environment  : "
                + ConfigManager.getEnvironment());
        System.out.println("Report Path  : "
                + executionDirectory.toAbsolutePath());
        System.out.println("========================================");
    }

    public static void finish() {
        endTime = LocalDateTime.now();
    }

    public static String getExecutionId() {
        return executionId;
    }

    public static Path getExecutionDirectory() {
        return executionDirectory;
    }

    public static Path getScreenshotDirectory() {
        return screenshotDirectory;
    }

    public static LocalDateTime getStartTime() {
        return startTime;
    }

    public static LocalDateTime getEndTime() {
        return endTime;
    }
}
