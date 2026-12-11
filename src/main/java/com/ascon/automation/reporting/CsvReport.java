package com.ascon.automation.reporting;

import com.ascon.automation.models.TestCaseResult;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.io.BufferedWriter;
import java.util.List;

public class CsvReport implements ReportGenerator {

    private String safe(String value) {

        if (value == null) {
            return "";
        }

        String trimmed = value.stripLeading();

        if (!trimmed.isEmpty()
                && "=+-@".indexOf(trimmed.charAt(0)) >= 0) {
            return "'" + value;
        }

        return value;
    }

    @Override
    public void generate(
            Path outputDirectory,
            List<TestCaseResult> results) throws Exception {

        Path file = outputDirectory.resolve(
                "Ascon-Test-Report.csv");

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(
                        "Test Case ID",
                        "Module",
                        "Test Type",
                        "Test Scenario",
                        "Preconditions",
                        "Expected Result",
                        "Actual Result",
                        "Status",
                        "Start Time",
                        "End Time",
                        "Duration (ms)",
                        "Screenshot",
                        "Failure Reason")
                .get();

        try (BufferedWriter writer =
                     Files.newBufferedWriter(
                             file, StandardCharsets.UTF_8);

             CSVPrinter printer =
                     new CSVPrinter(writer, format)) {

            for (TestCaseResult result : results) {

                printer.printRecord(

                        safe(result.testCaseId()),
                        safe(result.module()),
                        safe(result.testType().getDisplayName()),
                        safe(result.scenario()),
                        safe(result.preconditions()),
                        safe(result.expectedResult()),
                        safe(result.actualResult()),
                        result.status(),
                        result.startTime(),
                        result.endTime(),
                        result.durationMillis(),
                        safe(result.screenshotPath()),
                        safe(result.failureReason())
                );
            }
        }

        System.out.println("[REPORT] CSV: " + file);
    }
}
