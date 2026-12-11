package com.ascon.automation.listeners;

import com.ascon.automation.core.BrowserInfo;

import com.ascon.automation.core.ExecutionManager;
import com.ascon.automation.core.ResultCollector;
import com.ascon.automation.reporting.ReportManager;
import com.ascon.automation.utils.RunDiagnostics;

import org.testng.IExecutionListener;
import org.testng.IInvokedMethod;
import org.testng.IInvokedMethodListener;
import org.testng.ITestResult;
import org.testng.SkipException;

public class ExecutionListener implements IExecutionListener, IInvokedMethodListener {

    private final ThreadLocal<Boolean> skipCase = new ThreadLocal<>();

    @Override
    public void beforeInvocation(IInvokedMethod invocation, ITestResult result) {
        var method = invocation.getTestMethod();
        if (invocation.isTestMethod()) {
            Boolean skip = skipCase.get();
            if (skip == null ? ExecutionManager.shouldSkipRemaining() : skip) {
                result.setStatus(ITestResult.SKIP);
                result.setThrowable(new SkipException(ExecutionManager.SKIP_REMAINING_REASON));
            }
        } else if (method.isBeforeMethodConfiguration()) {
            if (skipCase.get() == null) skipCase.set(ExecutionManager.shouldSkipRemaining());
            if (skipCase.get()) result.setStatus(ITestResult.SKIP);
        } else if (method.isBeforeClassConfiguration() && ExecutionManager.shouldSkipRemaining()) {
            result.setStatus(ITestResult.SKIP);
        }
    }

    @Override
    public void afterInvocation(IInvokedMethod invocation, ITestResult result) {
        if (invocation.isTestMethod()) skipCase.remove();
    }

    @Override
    public void onExecutionStart() {

        BrowserInfo.reset();
        ExecutionManager.initialize();
        RunDiagnostics.start();
    }

    @Override
    public void onExecutionFinish() {

        ExecutionManager.finish();
        RunDiagnostics.finish();

        ResultCollector.printSummary();

        ReportManager.generateAll();

        System.out.println(
                "[EXECUTION] Start Time: "
                        + ExecutionManager.getStartTime());

        System.out.println(
                "[EXECUTION] End Time: "
                        + ExecutionManager.getEndTime());

        System.out.println(
                "[EXECUTION] Output Directory: "
                        + ExecutionManager
                                .getExecutionDirectory()
                                .toAbsolutePath());
    }
}
