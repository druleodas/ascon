package com.ascon.automation.reporting;

import com.ascon.automation.models.TestCaseResult;

import java.nio.file.Path;
import java.util.List;

public interface ReportGenerator {

    void generate(
            Path outputDirectory,
            List<TestCaseResult> results
    ) throws Exception;

}
