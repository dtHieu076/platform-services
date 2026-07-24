package com.workflowplatform.apitest.config;

/**
 * Central test configuration. All values can be overridden via -D system
 * properties (see pom.xml surefire systemPropertyVariables) or environment
 * variables, so the same suite can run against dev/staging/production.
 */
public final class TestConfig {

        private TestConfig() {
        }

        public static final String BASE_URL = System.getProperty(
                        "api.base.url", envOrDefault("API_BASE_URL", "http://localhost:8080/api/v1"));

        public static final String ENVIRONMENT_HEADER_VALUE = System.getProperty(
                        "api.environment", envOrDefault("API_ENVIRONMENT", "dev"));

        // Valid Bearer token for a platform_admin user - used for happy-path / RBAC
        // tests
        public static final String ADMIN_JWT = System.getProperty(
                        "api.admin.jwt", envOrDefault("API_ADMIN_JWT", "REPLACE_WITH_VALID_ADMIN_JWT"));

        // Valid Bearer token for a low-privilege "viewer" user - used for 403 tests
        public static final String VIEWER_JWT = System.getProperty(
                        "api.viewer.jwt", envOrDefault("API_VIEWER_JWT", "REPLACE_WITH_VALID_VIEWER_JWT"));

        // Intentionally malformed/expired token - used for 401 tests
        public static final String INVALID_JWT = "invalid.jwt.token";

        // Valid API key for a registered satellite service (X-Api-Key auth)
        public static final String VALID_API_KEY = System.getProperty(
                        "api.service.key", envOrDefault("API_SERVICE_KEY", "svc_REPLACE.rawsecret"));

        public static final String INVALID_API_KEY = "svc_invalid.doesnotexist";

        // Default response time SLA (ms) applied to all requests unless overridden
        // per-test
        public static final long DEFAULT_MAX_RESPONSE_TIME_MS = 3000L;

        private static String envOrDefault(String key, String fallback) {
                String value = System.getenv(key);
                return (value == null || value.isBlank()) ? fallback : value;
        }
}
