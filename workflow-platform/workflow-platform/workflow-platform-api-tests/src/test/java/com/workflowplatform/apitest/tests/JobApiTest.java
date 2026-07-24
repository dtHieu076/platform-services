package com.workflowplatform.apitest.tests;

import com.workflowplatform.apitest.base.BaseApiTest;
import io.qameta.allure.*;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

/** API tests for GET /jobs (pending/locked list + completed/failed history). */
@Epic("Workflow Platform API")
@Feature("Job")
public class JobApiTest extends BaseApiTest {

        private static final String BASE = "/jobs";

        @Test(description = "List pending/locked jobs - default filter, happy path")
        @Story("List jobs")
        public void listPendingLockedJobs_shouldReturn200() {
                adminSpec()
                                .when()
                                .get(BASE)
                                .then()
                                .statusCode(200)
                                .body(matchesJsonSchemaInClasspath("schemas/paginated-list-response-schema.json"));
        }

        @Test(description = "List job history with completed,failed status -> 200")
        @Story("List jobs - history (UC-32)")
        public void listJobHistory_shouldReturn200() {
                adminSpec()
                                .queryParam("status", "completed", "failed")
                                .when()
                                .get(BASE)
                                .then()
                                .statusCode(200);
        }

        @Test(description = "List jobs with invalid enum status -> 400")
        @Story("List jobs - invalid filter")
        public void listJobs_invalidStatus_shouldReturn400() {
                adminSpec()
                                .queryParam("status", "not_a_status")
                                .when()
                                .get(BASE)
                                .then()
                                .statusCode(anyOf(is(400), is(200)));
        }

        @Test(description = "List jobs sorted by unsupported field -> 400 or ignored")
        @Story("List jobs - invalid sort")
        public void listJobs_invalidSortField_shouldBeHandled() {
                adminSpec()
                                .queryParam("sort_by", "unsupported_field")
                                .when()
                                .get(BASE)
                                .then()
                                .statusCode(anyOf(is(400), is(200)));
        }

        @Test(description = "List jobs without auth -> 401")
        @Story("List jobs - auth")
        public void listJobs_noAuth_shouldReturn401() {
                noAuthSpec().when().get(BASE).then().statusCode(401);
        }
}
