package com.ascon.automation.tests;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.core.*;
import com.ascon.automation.models.*;
import com.ascon.automation.utils.BrowserDiagnostics;
import com.ascon.automation.utils.RunDiagnostics;
import com.ascon.automation.utils.ScreenshotManager;

import com.microsoft.playwright.Page;

import org.testng.ITestResult;
import org.testng.annotations.*;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.lang.reflect.Method;

@Listeners(com.ascon.automation.listeners.ExecutionListener.class)
public abstract class BaseTest {

    protected BrowserManager browserManager;
    protected Page page;
    private BrowserDiagnostics browserDiagnostics;
    private Throwable setupFailure;

    protected String getModuleProfile() {

        String className = getClass().getSimpleName();

        return className
                .replaceFirst("Test$", "")
                .toLowerCase(java.util.Locale.ROOT);
    }

    @BeforeMethod(alwaysRun = true)
    public void setUp(Method method) {

        StepLogger.clear();

        page = null;
        browserManager = new BrowserManager();

        try {

            page = browserManager.initialize(getModuleProfile());
            startDiagnostics(method);

            page.navigate(ConfigManager.getBaseUrl());

            System.out.println(
                    "[SETUP] Application opened: " + page.url());

        } catch (RuntimeException e) {

            setupFailure = e;
            StepLogger.fail(
                    "Initialize application",
                    "Application should open successfully",
                    "Application initialization failed");

            throw e;
        }
    }

    protected void startDiagnostics(Method method) {
        TestCaseInfo info = method.getAnnotation(TestCaseInfo.class);
        if (info != null) {
            RunDiagnostics.event("test.start", info.id(), "");
            browserDiagnostics = BrowserDiagnostics.start(page, info.id());
        }
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {

        try {

            Method method = result.getMethod()
                    .getConstructorOrMethod()
                    .getMethod();

            TestCaseInfo info =
                    method.getAnnotation(TestCaseInfo.class);

            if (info == null) {
                return;
            }

            TestStatus status = setupFailure != null ? TestStatus.FAIL : switch (result.getStatus()) {

                case ITestResult.SUCCESS -> TestStatus.PASS;
                case ITestResult.FAILURE -> TestStatus.FAIL;
                default -> TestStatus.SKIP;
            };

            String failureReason = "";

            Throwable failure = setupFailure != null ? setupFailure : result.getThrowable();
            if (failure != null && status == TestStatus.SKIP) {
                failureReason = failure.getMessage() == null
                        ? failure.getClass().getSimpleName() : failure.getMessage();
                StepLogger.skip("Test execution", info.expectedResult(), failureReason);
            } else if (failure != null) {
                failureReason = failure
                        .getClass().getSimpleName();

                StepLogger.fail(
                        "Test execution",
                        info.expectedResult(),
                        failureReason);
            }

            String actualResult = switch (status) {

                case PASS ->
                        "All test assertions passed";

                case FAIL ->
                        "Test failed: " + failureReason;

                case SKIP ->
                        failureReason.isBlank() ? "Test execution skipped" : failureReason;
            };

            String screenshotPath =
                    ScreenshotManager.capture(
                            page, info.id(), status);
            String diagnosticsPath = browserDiagnostics == null ? ""
                    : browserDiagnostics.finish(failure, status == TestStatus.FAIL);

            long startMillis = result.getStartMillis();
            long endMillis = result.getEndMillis();

            LocalDateTime start = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(startMillis),
                    ZoneId.systemDefault());

            LocalDateTime end = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(endMillis),
                    ZoneId.systemDefault());

            TestCaseResult testResult = new TestCaseResult(

                    info.id(),
                    info.module(),
                    info.scenario(),
                    info.type(),
                    info.preconditions(),
                    info.expectedResult(),
                    actualResult,

                    status,

                    start,
                    end,
                    Math.max(0, endMillis - startMillis),

                    screenshotPath,
                    failureReason,

                    StepLogger.getSteps(),
                    diagnosticsPath
            );

            ResultCollector.addResult(testResult);
            RunDiagnostics.event("test.finish", info.id(), status.name());

        } finally {

            try {

                try {
                    if (browserDiagnostics != null) browserDiagnostics.close();
                } finally {
                    if (browserManager != null) browserManager.close();
                }

            } finally {

                page = null;
                browserManager = null;
                browserDiagnostics = null;
                setupFailure = null;
                StepLogger.clear();
            }
        }
    }
}
