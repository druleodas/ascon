package com.ascon.automation.reporting;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.core.BrowserInfo;
import com.ascon.automation.core.ExecutionManager;
import com.ascon.automation.models.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JsonReport implements ReportGenerator {

    @Override
    public void generate(
            Path outputDirectory,
            List<TestCaseResult> results) throws Exception {

        ObjectMapper mapper = new ObjectMapper();

        mapper.registerModule(new JavaTimeModule());

        mapper.disable(
                SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        mapper.enable(
                SerializationFeature.INDENT_OUTPUT);

        long passed = results.stream()
                .filter(r -> r.status() == TestStatus.PASS)
                .count();

        long failed = results.stream()
                .filter(r -> r.status() == TestStatus.FAIL)
                .count();

        long skipped = results.stream()
                .filter(r -> r.status() == TestStatus.SKIP)
                .count();

        Map<String, Object> summary = new LinkedHashMap<>();

        summary.put("total", results.size());
        summary.put("passed", passed);
        summary.put("failed", failed);
        summary.put("skipped", skipped);

        summary.put(
                "passPercentage",
                results.isEmpty()
                        ? 0.0
                        : passed * 100.0 / results.size());

        Map<String, Object> report = new LinkedHashMap<>();

        report.put("project",
                ConfigManager.get("project.name"));

        report.put("application",
                ConfigManager.get("application.name"));

        report.put("executionId",
                ExecutionManager.getExecutionId());

        report.put("environment",
                ConfigManager.getEnvironment());

        String requesterIp = System.getProperty("qa.studio.requesterIp", "");
        if (!requesterIp.isBlank()) report.put("requesterIp", requesterIp);

        report.put("browser",
                BrowserInfo.getName());

        String browserVersion = BrowserInfo.getVersion();
        report.put("browserVersion",
                browserVersion.isEmpty() ? null : browserVersion);

        report.put("startTime",
                ExecutionManager.getStartTime());

        report.put("endTime",
                ExecutionManager.getEndTime());

        report.put("summary", summary);
        report.put("skippedByOperator", results.stream().anyMatch(result -> result.status() == TestStatus.SKIP
                && ExecutionManager.SKIP_REMAINING_REASON.equals(result.failureReason())));
        Map<String, Object> typeSummary = new LinkedHashMap<>();
        TestCoverage.summarize(results).forEach((type, c) -> typeSummary.put(type.name(),
            Map.of("total", c.total(), "passed", c.passed(), "failed", c.failed(),
                   "skipped", c.skipped(), "passPercentage", c.rate())));
        report.put("testTypeSummary", typeSummary);
        report.put("testCases", results);

        Path file = outputDirectory.resolve(
                "Ascon-Test-Report.json");

        mapper.writeValue(file.toFile(), report);

        System.out.println("[REPORT] JSON: " + file);
    }
}
