package com.workflowplatform.apitest.base;

import com.workflowplatform.apitest.config.TestConfig;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.testng.annotations.BeforeClass;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.lessThan;

/**
 * Base class for every API test class. Provides pre-configured
 * RequestSpecifications for the three auth modes used across the platform:
 * - adminSpec() : Bearer JWT, platform_admin role -> happy path / full CRUD
 * - viewerSpec() : Bearer JWT, low-privilege role -> 403 Forbidden checks
 * - noAuthSpec() : no Authorization header at all -> 401 Unauthenticated checks
 * - serviceSpec() : X-Api-Key auth for satellite services -> /sdk/* endpoints
 * Also wires the Allure + RestAssured logging filters so every request/response
 * pair is attached to the Allure report automatically.
 */
public abstract class BaseApiTest {

    protected RequestSpecification baseSpec;

    @BeforeClass(alwaysRun = true)
    public void setupBaseSpec() {
        baseSpec = new RequestSpecBuilder()
                .setBaseUri(TestConfig.BASE_URL)
                .setContentType(ContentType.JSON)
                .addHeader("X-Environment", TestConfig.ENVIRONMENT_HEADER_VALUE)
                .addFilter(new AllureRestAssured())
                .addFilter(new RequestLoggingFilter())
                .addFilter(new ResponseLoggingFilter())
                .build();
    }

    protected RequestSpecification adminSpec() {
        return given().spec(baseSpec).header("Authorization", "Bearer " + TestConfig.ADMIN_JWT);
    }

    protected RequestSpecification viewerSpec() {
        return given().spec(baseSpec).header("Authorization", "Bearer " + TestConfig.VIEWER_JWT);
    }

    protected RequestSpecification invalidAuthSpec() {
        return given().spec(baseSpec).header("Authorization", "Bearer " + TestConfig.INVALID_JWT);
    }

    protected RequestSpecification noAuthSpec() {
        // Explicitly build without the Authorization header
        return given()
                .baseUri(TestConfig.BASE_URL)
                .contentType(ContentType.JSON)
                .header("X-Environment", TestConfig.ENVIRONMENT_HEADER_VALUE)
                .filter(new AllureRestAssured());
    }

    protected RequestSpecification serviceSpec() {
        return given().spec(baseSpec).header("X-Api-Key", TestConfig.VALID_API_KEY);
    }

    protected RequestSpecification invalidServiceSpec() {
        return given().spec(baseSpec).header("X-Api-Key", TestConfig.INVALID_API_KEY);
    }

    /** Asserts the response arrived within the SLA threshold (ms). */
    protected void assertResponseTime(Response response, long maxMillis) {
        response.then().time(lessThan(maxMillis));
    }

    protected void assertResponseTime(Response response) {
        assertResponseTime(response, TestConfig.DEFAULT_MAX_RESPONSE_TIME_MS);
    }
}
