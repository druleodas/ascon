package com.ascon.automation.models;

import java.time.LocalDateTime;

public record TestStep(

        int stepNumber,
        String description,
        String expectedResult,
        String actualResult,
        TestStatus status,
        LocalDateTime timestamp

) {
}
