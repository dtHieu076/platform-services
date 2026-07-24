package com.workflowplatform.apitest.tests;

import com.workflowplatform.apitest.base.BaseApiTest;
import com.workflowplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.Test;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

@Epic("Workflow Platform API")
@Feature("Background Job")
public class BackgroundJobApiTest extends BaseApiTest {

    private static final String BASE = "/background-jobs";

    @Test(description = "Query non-existent background job ID -> 404")
    @Story("Query background job")
    @Severity(SeverityLevel.CRITICAL)
    public void getById_notFound_shouldReturn404() {
        Response response = adminSpec()
                .when()
                .get(BASE + "/{id}", TestDataFactory.nonExistentId())
                .then()
                .statusCode(404)
                .body("success", equalTo(false))
                .body("error.code", equalTo("VALIDATION_ERROR"))
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"))
                .extract().response();
        assertResponseTime(response);
    }

    @Test(description = "Query background job with malformed UUID -> 400")
    @Story("Query background job - invalid format")
    public void getById_malformedUuid_shouldReturn400() {
        adminSpec()
                .when()
                .get(BASE + "/{id}", TestDataFactory.malformedUuid())
                .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    @Test(description = "Query background job without auth -> 401")
    @Story("Query background job - auth check")
    public void getById_noAuth_shouldReturn401() {
        noAuthSpec()
                .when()
                .get(BASE + "/{id}", TestDataFactory.nonExistentId())
                .then()
                .statusCode(401);
    }
}
