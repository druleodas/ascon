package com.ascon.automation.models;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface TestCaseInfo {

    String id();

    String module();

    String scenario();

    String expectedResult();

    TestType type() default TestType.UNSPECIFIED;

    String preconditions() default "";
}
