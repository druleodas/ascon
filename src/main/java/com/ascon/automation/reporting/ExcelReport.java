package com.ascon.automation.reporting;

import com.ascon.automation.models.*;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.OutputStream;
import java.util.List;

public class ExcelReport implements ReportGenerator {

    @Override
    public void generate(
            Path outputDirectory,
            List<TestCaseResult> results) throws Exception {

        Path file = outputDirectory.resolve(
                "Ascon-Test-Report.xlsx");

        try (Workbook workbook = new XSSFWorkbook()) {

            CellStyle header = workbook.createCellStyle();

            header.setFillForegroundColor(
                    IndexedColors.DARK_BLUE.getIndex());

            header.setFillPattern(
                    FillPatternType.SOLID_FOREGROUND);

            Font font = workbook.createFont();

            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());

            header.setFont(font);

            CellStyle passStyle = statusStyle(
                    workbook, IndexedColors.LIGHT_GREEN);

            CellStyle failStyle = statusStyle(
                    workbook, IndexedColors.ROSE);

            CellStyle skipStyle = statusStyle(
                    workbook, IndexedColors.LIGHT_YELLOW);

            // Summary worksheet

            Sheet summary = workbook.createSheet("Summary");

            createHeader(summary, header,
                    "Metric", "Value");

            long passed = count(results, TestStatus.PASS);
            long failed = count(results, TestStatus.FAIL);
            long skipped = count(results, TestStatus.SKIP);

            writeRow(summary, 1, "Total", results.size());
            writeRow(summary, 2, "Passed", passed);
            writeRow(summary, 3, "Failed", failed);
            writeRow(summary, 4, "Skipped", skipped);

            Row percentageRow = summary.createRow(5);

            percentageRow.createCell(0)
                    .setCellValue("Pass Percentage");

            Cell percentage = percentageRow.createCell(1);

            percentage.setCellValue(
                    results.isEmpty()
                            ? 0.0
                            : passed * 1.0 / results.size());

            CellStyle percentStyle =
                    workbook.createCellStyle();

            percentStyle.setDataFormat(
                    workbook.createDataFormat()
                            .getFormat("0.00%"));

            percentage.setCellStyle(percentStyle);

            Sheet coverage = workbook.createSheet("Test Coverage");
            createHeader(coverage, header, "Test Type", "Total", "Passed", "Failed", "Skipped", "Pass Rate");
            int coverageRow = 1;
            for (var entry : TestCoverage.summarize(results).entrySet()) {
                var c = entry.getValue();
                Row row = writeRow(coverage, coverageRow++, entry.getKey().getDisplayName(),
                    c.total(), c.passed(), c.failed(), c.skipped(), c.rate() / 100);
                row.getCell(5).setCellStyle(percentStyle);
            }
            formatSheet(coverage, 6);
            // Test Cases worksheet

            Sheet cases = workbook.createSheet("Test Cases");

            createHeader(cases, header,

                    "Test Case ID",
                    "Module",
                    "Test Type",
                    "Scenario",
                    "Preconditions",
                    "Expected Result",
                    "Actual Result",
                    "Status",
                    "Start Time",
                    "End Time",
                    "Duration (ms)",
                    "Screenshot",
                    "Failure Reason");

            int rowNumber = 1;

            for (TestCaseResult result : results) {

                Row row = writeRow(cases, rowNumber++,

                        result.testCaseId(),
                        result.module(),
                        result.testType().getDisplayName(),
                        result.scenario(),
                        result.preconditions(),
                        result.expectedResult(),
                        result.actualResult(),
                        result.status(),
                        result.startTime(),
                        result.endTime(),
                        result.durationMillis(),
                        result.screenshotPath(),
                        result.failureReason());

                row.getCell(7).setCellStyle(
                        switch (result.status()) {
                            case PASS -> passStyle;
                            case FAIL -> failStyle;
                            case SKIP -> skipStyle;
                        });
            }

            // Execution Steps worksheet

            Sheet steps = workbook.createSheet(
                    "Execution Steps");

            createHeader(steps, header,

                    "Test Case ID",
                    "Step Number",
                    "Description",
                    "Expected Result",
                    "Actual Result",
                    "Status",
                    "Timestamp");

            rowNumber = 1;

            for (TestCaseResult result : results) {

                for (TestStep step : result.steps()) {

                    Row row = writeRow(steps, rowNumber++,

                            result.testCaseId(),
                            step.stepNumber(),
                            step.description(),
                            step.expectedResult(),
                            step.actualResult(),
                            step.status(),
                            step.timestamp());

                    row.getCell(5).setCellStyle(
                            switch (step.status()) {
                                case PASS -> passStyle;
                                case FAIL -> failStyle;
                                case SKIP -> skipStyle;
                            });
                }
            }

            formatSheet(summary, 2);
            formatSheet(cases, 13);
            formatSheet(steps, 7);

            try (OutputStream output =
                         Files.newOutputStream(file)) {

                workbook.write(output);
            }
        }

        System.out.println("[REPORT] Excel: " + file);
    }

    private long count(
            List<TestCaseResult> results,
            TestStatus status) {

        return results.stream()
                .filter(r -> r.status() == status)
                .count();
    }

    private CellStyle statusStyle(
            Workbook workbook,
            IndexedColors color) {

        CellStyle style = workbook.createCellStyle();

        style.setFillForegroundColor(color.getIndex());

        style.setFillPattern(
                FillPatternType.SOLID_FOREGROUND);

        return style;
    }

    private void createHeader(
            Sheet sheet,
            CellStyle style,
            String... headers) {

        Row row = sheet.createRow(0);

        for (int i = 0; i < headers.length; i++) {

            Cell cell = row.createCell(i);

            cell.setCellValue(headers[i]);
            cell.setCellStyle(style);
        }
    }

    private Row writeRow(
            Sheet sheet,
            int rowNumber,
            Object... values) {

        Row row = sheet.createRow(rowNumber);

        for (int i = 0; i < values.length; i++) {

            Cell cell = row.createCell(i);

            Object value = values[i];

            if (value instanceof Number number) {

                cell.setCellValue(number.doubleValue());

            } else {

                cell.setCellValue(
                        value == null ? "" : value.toString());
            }
        }

        return row;
    }

    private void formatSheet(
            Sheet sheet,
            int columns) {

        sheet.createFreezePane(0, 1);

        for (int i = 0; i < columns; i++) {

            sheet.autoSizeColumn(i);

            sheet.setColumnWidth(
                    i,
                    Math.min(
                            sheet.getColumnWidth(i) + 512,
                            15000));
        }

        sheet.setAutoFilter(
                new org.apache.poi.ss.util.CellRangeAddress(
                        0, sheet.getLastRowNum(),
                        0, columns - 1));
    }
}
