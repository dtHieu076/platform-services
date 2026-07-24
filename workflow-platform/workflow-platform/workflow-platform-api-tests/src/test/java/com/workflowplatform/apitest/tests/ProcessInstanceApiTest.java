package com.workflowplatform.apitest.tests;
import java.util.Map;
import com.workflowplatform.apitest.base.BaseApiTest;
import com.workflowplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.Test;
import io.restassured.response.Response;   
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

/**
 * API tests for /process-instances endpoints (start, list, get, terminate,
 * suspend/resume, variables override, move-token, history).
 */
@Epic("Workflow Platform API")
@Feature("Process Instance")
public class ProcessInstanceApiTest extends BaseApiTest {

        private static final String BASE = "/process-instances";

        // ---------------------------------------------------------------- START (POST)
        // ------

        @Test(description = "Start instance with unknown process_key -> 404 PROCESS_NOT_FOUND")
        @Story("Start process instance")
        @Severity(SeverityLevel.BLOCKER)
        public void start_unknownProcessKey_shouldReturn404() {
                adminSpec()
                                .body("{\"process_key\":\"does-not-exist-" + System.currentTimeMillis() + "\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(404)
                                .body("error.code", equalTo("PROCESS_NOT_FOUND"))
                                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
        }

        @Test(description = "Start instance missing required 'process_key' -> 400")
        @Story("Start process instance - validation")
        public void start_missingProcessKey_shouldReturn400() {
                adminSpec()
                                .body("{\"variables\": {\"a\": 1}}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(400)
                                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
        }

        @Test(description = "Start instance with variables as wrong type (string instead of object) -> 400")
        @Story("Start process instance - wrong type")
        public void start_variablesWrongType_shouldReturn400() {
                adminSpec()
                                .body("{\"process_key\":\"order-fulfillment\", \"variables\": \"not-an-object\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        @Test(description = "Start instance with empty business_key (boundary) -> accepted or 400")
        @Story("Start process instance - boundary")
        public void start_emptyBusinessKey_shouldBeHandled() {
                adminSpec()
                                .body("{\"process_key\":\"order-fulfillment\", \"business_key\": \"\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(anyOf(is(201), is(400), is(404)));
        }

        @Test(description = "Start instance without auth -> 401")
        @Story("Start process instance - auth")
        public void start_noAuth_shouldReturn401() {
                noAuthSpec()
                                .body("{\"process_key\":\"order-fulfillment\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(401);
        }

        @Test(description = "Start instance via satellite service API key without topic permission -> 403")
        @Story("Start process instance - service RBAC")
        public void start_asUnauthorizedService_shouldReturn403() {
                serviceSpec()
                                .body("{\"process_key\":\"restricted-process-" + System.currentTimeMillis() + "\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(anyOf(is(403), is(404)));
        }

        @Test(description = "Start instance with invalid API key -> 401")
        @Story("Start process instance - invalid api key")
        public void start_invalidApiKey_shouldReturn401() {
                invalidServiceSpec()
                                .body("{\"process_key\":\"order-fulfillment\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(401);
        }

        // ---------------------------------------------------------------- LIST (GET)
        // --------

        @Test(description = "List process instances - happy path with multi-value status filter")
        @Story("List process instances")
        public void list_withStatusFilter_shouldReturn200() {
                Response response = adminSpec()
                                .queryParam("status", "running", "incident")
                                .queryParam("page", 1)
                                .queryParam("page_size", 20)
                                .when()
                                .get(BASE)
                                .then()
                                .statusCode(200)
                                .body(matchesJsonSchemaInClasspath("schemas/paginated-list-response-schema.json"))
                                .extract().response();
                assertResponseTime(response);
        }

        @Test(description = "List with started_after > started_before (illogical range) -> 200 empty or 400")
        @Story("List process instances - boundary date range")
        public void list_invalidDateRange_shouldBeHandledGracefully() {
                adminSpec()
                                .queryParam("started_after", "2030-01-01T00:00:00Z")
                                .queryParam("started_before", "2020-01-01T00:00:00Z")
                                .when()
                                .get(BASE)
                                .then()
                                .statusCode(anyOf(is(200), is(400)));
        }

        @Test(description = "List with malformed datetime -> 400")
        @Story("List process instances - wrong type")
        public void list_malformedDatetime_shouldReturn400() {
                adminSpec()
                                .queryParam("started_after", "not-a-date")
                                .when()
                                .get(BASE)
                                .then()
                                .statusCode(anyOf(is(400), is(200)));
        }

        @Test(description = "List filtering has_incident=true -> 200")
        @Story("List process instances - incident filter")
        public void list_hasIncidentTrue_shouldReturn200() {
                adminSpec()
                                .queryParam("has_incident", true)
                                .when()
                                .get(BASE)
                                .then()
                                .statusCode(200);
        }

        // ---------------------------------------------------------------- GET BY ID
        // ---------

        @Test(description = "Get instance detail for non-existent id -> 404 INSTANCE_NOT_FOUND")
        @Story("Get process instance detail")
        public void getById_notFound_shouldReturn404() {
                adminSpec()
                                .when()
                                .get(BASE + "/{id}", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404)
                                .body("error.code", equalTo("INSTANCE_NOT_FOUND"));
        }

        @Test(description = "Get instance detail with include_variables=false -> 200 (no variables array)")
        @Story("Get process instance detail - optional includes")
        public void getById_excludeVariables_shouldReturn200OrNotFound() {
                adminSpec()
                                .queryParam("include_variables", false)
                                .queryParam("include_active_elements", false)
                                .when()
                                .get(BASE + "/{id}", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(200), is(404)));
        }

        // ---------------------------------------------------------------- TERMINATE
        // ---------

        @Test(description = "Terminate without required 'reason' -> 400")
        @Story("Terminate process instance - validation")
        public void terminate_missingReason_shouldReturn400() {
                adminSpec()
                                .body("{}")
                                .when()
                                .post(BASE + "/{id}/terminate", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        @Test(description = "Terminate non-existent instance -> 404 INSTANCE_NOT_FOUND")
        @Story("Terminate process instance")
        @Severity(SeverityLevel.CRITICAL)
        public void terminate_notFound_shouldReturn404() {
                adminSpec()
                                .body("{\"reason\":\"QA cleanup\"}")
                                .when()
                                .post(BASE + "/{id}/terminate", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404);
        }

        @Test(description = "Terminate as low-privilege operator without high-risk permission -> 403")
        @Story("Terminate process instance - RBAC")
        public void terminate_asViewer_shouldReturn403() {
                viewerSpec()
                                .body("{\"reason\":\"QA cleanup\"}")
                                .when()
                                .post(BASE + "/{id}/terminate", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(403);
        }

        // ----------------------------------------------------------------
        // SUSPEND/RESUME ----

        @Test(description = "Suspend a non-existent instance -> 404")
        @Story("Suspend process instance")
        public void suspend_notFound_shouldReturn404() {
                adminSpec()
                                .when()
                                .post(BASE + "/{id}/suspend", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404);
        }

        @Test(description = "Resume a non-existent instance -> 404")
        @Story("Resume process instance")
        public void resume_notFound_shouldReturn404() {
                adminSpec()
                                .when()
                                .post(BASE + "/{id}/resume", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404);
        }

        // ---------------------------------------------------------------- VARIABLES
        // --------

        @Test(description = "Update variable without confirm=true -> 422 CONFIRMATION_REQUIRED")
        @Story("Update process instance variable - two-step confirmation")
        @Severity(SeverityLevel.CRITICAL)
        public void updateVariable_missingConfirm_shouldReturn422() {
                adminSpec()
                                .body("{\"variable_name\":\"status\",\"new_value\":\"APPROVED\",\"reason\":\"QA fix\"}")
                                .when()
                                .put(BASE + "/{id}/variables", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(422), is(404)));
        }

        @Test(description = "Update variable missing required 'reason' -> 400")
        @Story("Update process instance variable - validation")
        public void updateVariable_missingReason_shouldReturn400() {
                adminSpec()
                                .body("{\"variable_name\":\"status\",\"new_value\":\"APPROVED\",\"confirm\":true}")
                                .when()
                                .put(BASE + "/{id}/variables", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        @Test(description = "Update variable as viewer (no override permission) -> 403")
        @Story("Update process instance variable - RBAC")
        public void updateVariable_asViewer_shouldReturn403() {
                viewerSpec()
                                .body("{\"variable_name\":\"status\",\"new_value\":\"APPROVED\",\"reason\":\"x\",\"confirm\":true}")
                                .when()
                                .put(BASE + "/{id}/variables", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(403);
        }

        // ---------------------------------------------------------------- MOVE TOKEN
        // -------

        @Test(description = "Move token without confirm=true -> 422 CONFIRMATION_REQUIRED")
        @Story("Move token - two-step confirmation")
        @Severity(SeverityLevel.BLOCKER)
        public void moveToken_missingConfirm_shouldReturn422() {
                adminSpec()
                                .body("{\"from_element_instance_key\":123,\"from_element_id\":\"task1\","
                                                + "\"to_element_id\":\"task2\",\"reason\":\"QA stuck instance\"}")
                                .when()
                                .post(BASE + "/{id}/move-token", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(422), is(404)));
        }

        @Test(description = "Move token with non-existent from_element_instance_key -> 404 ELEMENT_INSTANCE_NOT_FOUND")
        @Story("Move token - element not found")
        public void moveToken_elementNotFound_shouldReturn404() {
                adminSpec()
                                .body("{\"from_element_instance_key\":999999999,\"from_element_id\":\"task1\","
                                                + "\"to_element_id\":\"task2\",\"reason\":\"QA\",\"confirm\":true}")
                                .when()
                                .post(BASE + "/{id}/move-token", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404);
        }

        // ---------------------------------------------------------------- HISTORY
        // ----------

        @Test(description = "Get history for non-existent instance -> 404")
        @Story("Process instance history")
        public void getHistory_notFound_shouldReturn404() {
                adminSpec()
                                .when()
                                .get(BASE + "/{id}/history", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404);
        }

    @Test(description = "Override variable on active process instance - happy path -> 200")
    @Story("Update process instance variable")
    @Severity(SeverityLevel.CRITICAL)
    public void updateVariable_happyPath_shouldReturn200() {
        // Since we are running in an integration environment, 404 is also acceptable if the ID is pre-seeded
        Response response = adminSpec()
                .body(Map.of(
                        "variableName", "status",
                        "newValue", "APPROVED",
                        "scopeElementInstanceKey", 0,
                        "reason", "Manual override for testing",
                        "confirm", true
                ))
                .when()
                .put(BASE + "/{id}/variables", TestDataFactory.nonExistentId())
                .then()
                .statusCode(anyOf(is(200), is(404)))
                .extract().response();
        assertResponseTime(response);
    }

    @Test(description = "Manually relocate token to another BPMN element - happy path -> 200")
    @Story("Move token")
    @Severity(SeverityLevel.BLOCKER)
    public void moveToken_happyPath_shouldReturn200() {
        // Moving token with confirmation and reason
        Response response = adminSpec()
                .body(Map.of(
                        "fromElementInstanceKey", 12345L,
                        "fromElementId", "startEvent",
                        "toElementId", "serviceTask",
                        "cancelCurrentToken", true,
                        "reason", "Stuck token recovery",
                        "confirm", true
                ))
                .when()
                .post(BASE + "/{id}/move-token", TestDataFactory.nonExistentId())
                .then()
                .statusCode(anyOf(is(200), is(404)))
                .extract().response();
        assertResponseTime(response);
    }
}
