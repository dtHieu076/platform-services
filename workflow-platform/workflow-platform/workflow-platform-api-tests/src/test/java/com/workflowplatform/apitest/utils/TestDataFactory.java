package com.workflowplatform.apitest.utils;

import com.github.javafaker.Faker;

import java.util.UUID;

/**
 * Generates valid random test data plus boundary/edge-case values reused
 * across all test classes: empty string, null, whitespace-only, over-max-length
 * string, and a non-existent (but well-formed) UUID for 404 scenarios.
 */
public final class TestDataFactory {

    private static final Faker FAKER = new Faker();

    private TestDataFactory() { }

    public static String randomTeamName() {
        return "team-" + FAKER.lorem().word().toLowerCase() + "-" + System.currentTimeMillis();
    }

    public static String randomServiceName() {
        return ("svc-" + FAKER.lorem().word() + "-" + System.currentTimeMillis())
                .toLowerCase().replaceAll("[^a-z0-9_-]", "-");
    }

    public static String randomEmail() {
        return "qa+" + System.currentTimeMillis() + "@example.com";
    }

    public static String randomDisplayName() {
        return FAKER.name().fullName();
    }

    public static String randomProcessKey() {
        return "test-process-" + System.currentTimeMillis();
    }

    /** Random UUID that is well-formed but guaranteed not to exist in the system. */
    public static String nonExistentId() {
        return UUID.randomUUID().toString();
    }

    public static final String EMPTY_STRING = "";
    public static final String WHITESPACE_STRING = "   ";
    public static final String NULL_STRING = null;

    /** String longer than any realistic VARCHAR(255) column - for max-length boundary tests. */
    public static String tooLongString(int length) {
        return "A".repeat(length);
    }

    public static String oversizedName() {
        return tooLongString(300); // exceeds VARCHAR(255) columns used across the schema
    }

    public static String malformedUuid() {
        return "not-a-valid-uuid";
    }

    public static String sqlInjectionAttempt() {
        return "'; DROP TABLE process_definitions; --";
    }

    public static String xssAttempt() {
        return "<script>alert('xss')</script>";
    }
}
