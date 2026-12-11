package com.ascon.automation.reporting;
import com.ascon.automation.models.*;
import java.util.*;
final class TestCoverage {
    record Counts(long total, long passed, long failed, long skipped) {
        double rate() { return total == 0 ? 0 : passed * 100.0 / total; }
    }
    static Map<TestType, Counts> summarize(List<TestCaseResult> results) {
        Map<TestType, Counts> out = new LinkedHashMap<>();
        for (TestType type : TestType.values()) {
            var rows = results.stream().filter(r -> r.testType() == type).toList();
            if (!rows.isEmpty()) out.put(type, new Counts(rows.size(),
                rows.stream().filter(r -> r.status() == TestStatus.PASS).count(),
                rows.stream().filter(r -> r.status() == TestStatus.FAIL).count(),
                rows.stream().filter(r -> r.status() == TestStatus.SKIP).count()));
        }
        return out;
    }
}
