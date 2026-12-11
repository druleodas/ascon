package com.ascon.automation.core;

import com.ascon.automation.models.TestStep;
import com.ascon.automation.models.TestStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class StepLogger {

    private static final ThreadLocal<List<TestStep>> steps =
            ThreadLocal.withInitial(ArrayList::new);

    private StepLogger() {
    }

    public static void pass(
            String description,
            String expected,
            String actual) {

        add(description, expected, actual, TestStatus.PASS);
    }

    public static void fail(
            String description,
            String expected,
            String actual) {

        add(description, expected, actual, TestStatus.FAIL);
    }

    public static void skip(
            String description,
            String expected,
            String actual) {

        add(description, expected, actual, TestStatus.SKIP);
    }

    private static void add(
            String description,
            String expected,
            String actual,
            TestStatus status) {

        List<TestStep> currentSteps = steps.get();

        TestStep step = new TestStep(
                currentSteps.size() + 1,
                description,
                expected,
                actual,
                status,
                LocalDateTime.now());

        currentSteps.add(step);

        System.out.println(
                "[" + status + "] " + description);

        System.out.println(
                "[EXPECTED] " + expected);

        System.out.println(
                "[ACTUAL] " + actual);
    }

    public static List<TestStep> getSteps() {

        return List.copyOf(steps.get());
    }

    public static void clear() {

        steps.remove();
    }
}
