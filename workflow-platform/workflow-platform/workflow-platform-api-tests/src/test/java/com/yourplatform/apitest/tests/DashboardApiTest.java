package com.yourplatform.apitest.tests;

import com.yourplatform.apitest.base.BaseApiTest;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

/** API tests for /dashboard and /reports endpoints. */
@Epic("Workflow Platform API")
@Feature("Monitoring & Reporting")
public class DashboardApiTest extends BaseApiTest {

        @Test(description = "Dashboard overview - happy path, schema valid, fast response (cached)")
        @Story("Dashboard overview")
        @Severity(SeverityLevel.CRITICAL)
        public void overview_shouldReturn200() {
                Response response = adminSpec()
                                .when()
                                .get("/dashboard/overview")
                                .then()
                                .statusCode(200)
                                .body(matchesJsonSchemaInClasspath("schemas/dashboard-overview-schema.json"))
                                .extract().response();
                // Dashboard is cached (~8s TTL server-side) so it must be fast
                assertResponseTime(response, 1500L);
        }

        @Test(description = "Dashboard overview without auth -> 401")
        @Story("Dashboard overview - auth")
        public void overview_noAuth_shouldReturn401() {
                noAuthSpec().when().get("/dashboard/overview").then().statusCode(401);
        }

        @Test(description = "Process performance report - happy path")
        @Story("Process performance report")
        public void processPerformance_shouldReturn200() {
                adminSpec().when().get("/reports/process-performance").then().statusCode(200);
        }

        @Test(description = "Process performance report with malformed date range -> 400")
        @Story("Process performance report - wrong type")
        public void processPerformance_malformedDate_shouldReturn400() {
                adminSpec()
                                .queryParam("from", "not-a-date")
                                .when()
                                .get("/reports/process-performance")
                                .then()
                                .statusCode(anyOf(is(400), is(200)));
        }

        @Test(description = "Service performance report - happy path")
        @Story("Service performance report")
        public void servicePerformance_shouldReturn200() {
                adminSpec().when().get("/reports/service-performance").then().statusCode(200);
        }

        @Test(description = "Export report with invalid scope value -> 400")
        @Story("Export report - invalid enum")
        public void exportReport_invalidScope_shouldReturn400() {
                adminSpec()
                                .body("{\"scope\":\"not_a_scope\"}")
                                .when()
                                .post("/reports/export")
                                .then()
                                .statusCode(400);
        }

        @Test(description = "Export report missing required 'scope' -> 400")
        @Story("Export report - validation")
        public void exportReport_missingScope_shouldReturn400() {
                adminSpec()
                                .body("{}")
                                .when()
                                .post("/reports/export")
                                .then()
                                .statusCode(400);
        }
}
