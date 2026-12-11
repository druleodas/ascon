package com.ascon.automation.models;

import java.time.LocalDateTime;
import java.util.List;

public record TestCaseResult(

        String testCaseId,
        String module,
        String scenario,

        TestType testType,
        String preconditions,

        String expectedResult,
        String actualResult,
        TestStatus status,

        LocalDateTime startTime,
        LocalDateTime endTime,
        long durationMillis,

        String screenshotPath,
        String failureReason,

        List<TestStep> steps,
        String diagnosticsPath

) {

    public TestCaseResult {

        testType = testType == null
                ? TestType.UNSPECIFIED
                : testType;

        preconditions = preconditions == null
                ? ""
                : preconditions;

        steps = steps == null
                ? List.of()
                : List.copyOf(steps);

        diagnosticsPath = diagnosticsPath == null ? "" : diagnosticsPath;
    }

    public TestCaseResult(String testCaseId, String module, String scenario,
                          TestType testType, String preconditions, String expectedResult,
                          String actualResult, TestStatus status, LocalDateTime startTime,
                          LocalDateTime endTime, long durationMillis, String screenshotPath,
                          String failureReason, List<TestStep> steps) {
        this(testCaseId, module, scenario, testType, preconditions, expectedResult,
                actualResult, status, startTime, endTime, durationMillis, screenshotPath,
                failureReason, steps, "");
    }

    // Backward compatibility for existing test cases
    // and framework verification scripts.

    public TestCaseResult(

            String testCaseId,
            String module,
            String scenario,
            String expectedResult,
            String actualResult,
            TestStatus status,
            LocalDateTime startTime,
            LocalDateTime endTime,
            long durationMillis,
            String screenshotPath,
            String failureReason,
            List<TestStep> steps

    ) {

        this(
                testCaseId,
                module,
                scenario,
                TestType.UNSPECIFIED,
                "",
                expectedResult,
                actualResult,
                status,
                startTime,
                endTime,
                durationMillis,
                screenshotPath,
                failureReason,
                steps
        );
    }
}
