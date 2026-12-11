package com.ascon.automation.utils;

import com.ascon.automation.core.ExecutionManager;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.io.IOException;

public final class TestAssetRegistry {

    private TestAssetRegistry() {
    }

    private static String csv(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    public static synchronized void record(
            String testCaseId,
            String name,
            String serial,
            String state) {

        try {

            Path directory =
                    ExecutionManager.getExecutionDirectory();

            Files.createDirectories(directory);

            Path file = directory.resolve("test-assets.csv");

            if (!Files.exists(file)) {

                Files.writeString(
                        file,
                        "Execution ID,Test Case ID,Asset Name,"
                        + "Serial Number,Timestamp,State\n",
                        StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE_NEW
                );
            }

            String row = String.join(",",
                    csv(directory.getFileName().toString()),
                    csv(testCaseId),
                    csv(name),
                    csv(serial),
                    csv(LocalDateTime.now().toString()),
                    csv(state)
            ) + "\n";

            Files.writeString(
                    file,
                    row,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.APPEND
            );

            if ("SUBMISSION_ATTEMPTED".equals(state)) {
                RunDiagnostics.trackAsset(testCaseId, name, serial);
            }

            System.out.println(
                    "[TEST ASSET] " + state
                    + " | " + name
                    + " | " + serial
            );

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Unable to register test asset", e
            );
        }
    }
}
