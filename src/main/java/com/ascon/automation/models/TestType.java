package com.ascon.automation.models;

public enum TestType {

    POSITIVE("Positive"),
    NEGATIVE("Negative"),
    FUNCTIONAL("Functional"),
    VALIDATION("Validation"),
    BOUNDARY("Boundary"),
    UI("UI"),
    EDGE_CASE("Edge Case"),
    ERROR_HANDLING("Error Handling"),
    SECURITY("Security"),
    UNSPECIFIED("Unspecified");

    private final String displayName;

    TestType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
