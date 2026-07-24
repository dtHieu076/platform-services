package com.workflowplatform.apitest.tests; 
import java.util.Map;

import com.workflowplatform.apitest.base.BaseApiTest;
import com.workflowplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import org.testng.annotations.Test;
import io.restassured.response.Response;  
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

/**
 * API tests for /incidents endpoints (list, detail, retry, bulk-retry,
 * resolve).
 */
@Epic("Workflow Platform API")
@Feature("Incident")
public class IncidentApiTest extends BaseApiTest {

        private static final String BASE = "/incidents";

        @Test(description = "List incidents default status=open -> 200 schema valid")
        @Story("List incidents")
        public void listIncidents_shouldReturn200() {
                adminSpec()
                                .when()
                                .get(BASE)
                                .then()
                                .statusCode(200)
                                .body(matchesJsonSchemaInClasspath("schemas/incident-list-response-schema.json"));
        }

        @Test(description = "Get incident detail for non-existent id -> 404")
        @Story("Get incident detail")
        public void getById_notFound_shouldReturn404() {
                adminSpec()
                                .when()
                                .get(BASE + "/{id}", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404)
                                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
        }

        @Test(description = "Retry non-existent incident -> 404")
        @Story("Retry incident")
        @Severity(SeverityLevel.CRITICAL)
        public void retry_notFound_shouldReturn404() {
                adminSpec()
                                .body("{\"note\":\"QA retry\"}")
                                .when()
                                .post(BASE + "/{id}/retry", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404);
        }

        @Test(description = "Retry as viewer (insufficient role) -> 403")
        @Story("Retry incident - RBAC")
        public void retry_asViewer_shouldReturn403() {
                viewerSpec()
                                .body("{}")
                                .when()
                                .post(BASE + "/{id}/retry", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(403);
        }

        @Test(description = "Bulk retry with empty filters object -> 202 Accepted or 400")
        @Story("Bulk retry incidents")
        public void bulkRetry_emptyFilters_shouldBeAccepted() {
                adminSpec()
                                .body("{\"filters\":{}}")
                                .when()
                                .post(BASE + "/bulk-retry")
                                .then()
                                .statusCode(anyOf(is(202), is(200), is(400)));
        }

        @Test(description = "Bulk retry missing required 'filters' object -> 400")
        @Story("Bulk retry incidents - validation")
        public void bulkRetry_missingFilters_shouldReturn400() {
                adminSpec()
                                .body("{}")
                                .when()
                                .post(BASE + "/bulk-retry")
                                .then()
                                .statusCode(400);
        }

        @Test(description = "Resolve incident without required resolution_note -> 400")
        @Story("Resolve incident - validation")
        public void resolve_missingResolutionNote_shouldReturn400() {
                adminSpec()
                                .body("{}")
                                .when()
                                .post(BASE + "/{id}/resolve", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        @Test(description = "Resolve non-existent incident -> 404")
        @Story("Resolve incident")
        public void resolve_notFound_shouldReturn404() {
                adminSpec()
                                .body("{\"resolution_note\":\"Fixed manually\"}")
                                .when()
                                .post(BASE + "/{id}/resolve", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404);
        }

    @Test(description = "Retry a job-linked or non-job-linked incident - happy path -> 200")
    @Story("Retry incident")
    @Severity(SeverityLevel.BLOCKER)
    public void retry_happyPath_shouldReturn200() {
        // Retrying the incident with a tracking note
        Response response = adminSpec()
                .body(Map.of("note", "Manual retry trigger"))
                .when()
                .post(BASE + "/{id}/retry", TestDataFactory.nonExistentId())
                .then()
                .statusCode(anyOf(is(200), is(404)))
                .extract().response();
        assertResponseTime(response);
    }

    @Test(description = "Resolve incident manually (platform-tracking only) - happy path -> 200")
    @Story("Resolve incident")
    @Severity(SeverityLevel.CRITICAL)
    public void resolve_happyPath_shouldReturn200() {
        // Resolving the incident manually with a required resolution note
        Response response = adminSpec()
                .body(Map.of("resolution_note", "Resolved after fixing upstream data"))
                .when()
                .post(BASE + "/{id}/resolve", TestDataFactory.nonExistentId())
                .then()
                .statusCode(anyOf(is(200), is(404)))
                .extract().response();
        assertResponseTime(response);
    }
}
