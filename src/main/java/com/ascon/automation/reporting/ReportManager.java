package com.ascon.automation.reporting;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.core.ExecutionManager;
import com.ascon.automation.core.ResultCollector;
import com.ascon.automation.models.TestCaseResult;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ReportManager {

    private ReportManager() {
    }

    public static void generateAll() {

        Path outputDirectory =
                ExecutionManager.getExecutionDirectory();

        List<TestCaseResult> results =
                ResultCollector.getResults();

        List<String> errors = new ArrayList<>();

        System.out.println("========================================");
        System.out.println(" AUTOMATIC REPORT GENERATION");
        System.out.println("========================================");

        generate("json", new JsonReport(),
                outputDirectory, results, errors);

        generate("csv", new CsvReport(),
                outputDirectory, results, errors);

        generate("excel", new ExcelReport(),
                outputDirectory, results, errors);

        generate("html", new HtmlReport(),
                outputDirectory, results, errors);

        generate("pdf", new PdfReport(),
                outputDirectory, results, errors);

        System.out.println("========================================");

        if (!errors.isEmpty()) {

            throw new IllegalStateException(
                    "Report generation failed: " + errors);
        }
    }

    private static void generate(
            String format,
            ReportGenerator generator,
            Path directory,
            List<TestCaseResult> results,
            List<String> errors) {

        if (!ConfigManager.getBoolean(
                "report." + format, true)) {
            return;
        }

        try {

            generator.generate(directory, results);

        } catch (Exception e) {

            errors.add(format);

            System.err.println(
                    "[REPORT ERROR] " + format
                            + ": " + e.getClass().getSimpleName());
        }
    }
}
