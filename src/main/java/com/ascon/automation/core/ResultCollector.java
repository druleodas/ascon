package com.ascon.automation.core;

import com.ascon.automation.models.TestCaseResult;
import com.ascon.automation.models.TestStatus;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ResultCollector {

    private static final List<TestCaseResult> results =
            new CopyOnWriteArrayList<>();

    private ResultCollector() {
    }

    public static void addResult(TestCaseResult result) {

        results.add(result);

        System.out.println(
                "[RESULT] "
                        + result.testCaseId()
                        + " | "
                        + result.status()
                        + " | "
                        + result.durationMillis()
                        + " ms");
    }

    public static List<TestCaseResult> getResults() {

        return List.copyOf(results);
    }

    public static long getTotalCount() {

        return results.size();
    }

    public static long getPassedCount() {

        return countByStatus(TestStatus.PASS);
    }

    public static long getFailedCount() {

        return countByStatus(TestStatus.FAIL);
    }

    public static long getSkippedCount() {

        return countByStatus(TestStatus.SKIP);
    }

    private static long countByStatus(TestStatus status) {

        return results.stream()
                .filter(result -> result.status() == status)
                .count();
    }

    public static double getPassPercentage() {

        long total = getTotalCount();

        return total == 0
                ? 0.0
                : getPassedCount() * 100.0 / total;
    }

    public static void clear() {

        results.clear();
    }

    public static void printSummary() {

        System.out.println(
                "========================================");

        System.out.println(
                " ASCON ZNMS - EXECUTION SUMMARY");

        System.out.println(
                "========================================");

        System.out.println("Total   : " + getTotalCount());
        System.out.println("Passed  : " + getPassedCount());
        System.out.println("Failed  : " + getFailedCount());
        System.out.println("Skipped : " + getSkippedCount());

        System.out.printf(
                "Pass %%  : %.2f%%%n",
                getPassPercentage());

        System.out.println(
                "========================================");
    }
}
