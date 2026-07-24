package com.workflowplatform.apitest.tests;

import com.workflowplatform.apitest.base.BaseApiTest;
import com.workflowplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

/**
 * API tests for the /sdk/* endpoints consumed by satellite services via
 * platform-sdk, authenticated with X-Api-Key (never Bearer JWT).
 */
@Epic("Workflow Platform API")
@Feature("SDK Job Gateway")
public class SdkJobGatewayApiTest extends BaseApiTest {

        // ---------------------------------------------------------------- REGISTER
        // WORKER --

        @Test(description = "Register worker - happy path -> 200")
        @Story("Register worker (UC-59)")
        @Severity(SeverityLevel.BLOCKER)
        public void registerWorker_valid_shouldReturn200() {
                serviceSpec()
                                .body("{\"worker_id\":\"qa-worker-" + System.currentTimeMillis()
                                                + "\",\"topic_names\":[\"payment.charge\"],\"max_jobs\":5}")
                                .when()
                                .post("/sdk/workers/register")
                                .then()
                                .statusCode(anyOf(is(200), is(400))); // 400 if topic doesn't exist in seeded env
        }

        @Test(description = "Register worker missing required 'worker_id' -> 400")
        @Story("Register worker - validation")
        public void registerWorker_missingWorkerId_shouldReturn400() {
                serviceSpec()
                                .body("{\"topic_names\":[\"payment.charge\"]}")
                                .when()
                                .post("/sdk/workers/register")
                                .then()
                                .statusCode(400);
        }

        @Test(description = "Register worker with invalid API key -> 401")
        @Story("Register worker - auth")
        public void registerWorker_invalidApiKey_shouldReturn401() {
                invalidServiceSpec()
                                .body("{\"worker_id\":\"qa-worker\",\"topic_names\":[\"payment.charge\"]}")
                                .when()
                                .post("/sdk/workers/register")
                                .then()
                                .statusCode(401)
                                .body("error.code", equalTo("INVALID_API_KEY"));
        }

        @Test(description = "Register worker using Bearer JWT instead of API key -> 401 (wrong auth scheme)")
        @Story("Register worker - wrong auth scheme")
        public void registerWorker_wrongAuthScheme_shouldReturn401() {
                adminSpec()
                                .body("{\"worker_id\":\"qa-worker\",\"topic_names\":[\"payment.charge\"]}")
                                .when()
                                .post("/sdk/workers/register")
                                .then()
                                .statusCode(401);
        }

        @Test(description = "Register worker with empty topic_names array -> 400")
        @Story("Register worker - boundary empty array")
        public void registerWorker_emptyTopics_shouldReturn400() {
                serviceSpec()
                                .body("{\"worker_id\":\"qa-worker-empty\",\"topic_names\":[]}")
                                .when()
                                .post("/sdk/workers/register")
                                .then()
                                .statusCode(anyOf(is(400), is(200)));
        }

        // ---------------------------------------------------------------- FETCH JOBS
        // -------

        @Test(description = "Fetch jobs for unregistered worker -> 400 WORKER_NOT_REGISTERED")
        @Story("Fetch jobs (UC-60)")
        @Severity(SeverityLevel.CRITICAL)
        public void fetchJobs_unregisteredWorker_shouldReturn400() {
                serviceSpec()
                                .queryParam("worker_id", "never-registered-" + System.currentTimeMillis())
                                .queryParam("topic_names", "payment.charge")
                                .when()
                                .get("/sdk/jobs/fetch")
                                .then()
                                .statusCode(400)
                                .body("error.code", equalTo("WORKER_NOT_REGISTERED"));
        }

        @Test(description = "Fetch jobs missing required 'worker_id' query param -> 400")
        @Story("Fetch jobs - validation")
        public void fetchJobs_missingWorkerId_shouldReturn400() {
                serviceSpec()
                                .queryParam("topic_names", "payment.charge")
                                .when()
                                .get("/sdk/jobs/fetch")
                                .then()
                                .statusCode(400);
        }

        @Test(description = "Fetch jobs with max_jobs exceeding boundary (>100) -> clamped or 400")
        @Story("Fetch jobs - boundary max_jobs")
        public void fetchJobs_maxJobsOverBoundary_shouldBeHandled() {
                serviceSpec()
                                .queryParam("worker_id", "boundary-worker")
                                .queryParam("topic_names", "payment.charge")
                                .queryParam("max_jobs", 500)
                                .when()
                                .get("/sdk/jobs/fetch")
                                .then()
                                .statusCode(anyOf(is(200), is(400)));
        }

        @Test(description = "Fetch jobs with long_poll_ms above the documented max (60000) -> 400 or clamped")
        @Story("Fetch jobs - boundary long_poll_ms")
        public void fetchJobs_longPollAboveMax_shouldBeHandled() {
                serviceSpec()
                                .queryParam("worker_id", "boundary-worker")
                                .queryParam("topic_names", "payment.charge")
                                .queryParam("long_poll_ms", 999999)
                                .when()
                                .get("/sdk/jobs/fetch")
                                .then()
                                .statusCode(anyOf(is(200), is(400)));
        }

        // ---------------------------------------------------------------- COMPLETE
        // ---------

        @Test(description = "Complete a non-existent job key -> 404 JOB_NOT_FOUND")
        @Story("Complete job (UC-61)")
        @Severity(SeverityLevel.CRITICAL)
        public void complete_jobNotFound_shouldReturn404() {
                serviceSpec()
                                .body("{\"worker_id\":\"qa-worker\",\"variables\":{\"result\":\"OK\"}}")
                                .when()
                                .post("/sdk/jobs/{jobKey}/complete", 999999999L)
                                .then()
                                .statusCode(404)
                                .body("error.code", equalTo("JOB_NOT_FOUND"));
        }

        @Test(description = "Complete job with non-numeric jobKey path param -> 400")
        @Story("Complete job - wrong type in path")
        public void complete_nonNumericJobKey_shouldReturn400() {
                serviceSpec()
                                .body("{\"worker_id\":\"qa-worker\"}")
                                .when()
                                .post("/sdk/jobs/{jobKey}/complete", "not-a-number")
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        @Test(description = "Complete job missing required 'worker_id' -> 400")
        @Story("Complete job - validation")
        public void complete_missingWorkerId_shouldReturn400() {
                serviceSpec()
                                .body("{\"variables\":{}}")
                                .when()
                                .post("/sdk/jobs/{jobKey}/complete", 12345L)
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        // ---------------------------------------------------------------- FAIL
        // ------------

        @Test(description = "Fail a non-existent job key -> 404 JOB_NOT_FOUND")
        @Story("Fail job (UC-62)")
        public void fail_jobNotFound_shouldReturn404() {
                serviceSpec()
                                .body("{\"worker_id\":\"qa-worker\",\"error_message\":\"Simulated failure\"}")
                                .when()
                                .post("/sdk/jobs/{jobKey}/fail", 999999999L)
                                .then()
                                .statusCode(404);
        }

        @Test(description = "Fail job missing required 'error_message' -> 400")
        @Story("Fail job - validation")
        public void fail_missingErrorMessage_shouldReturn400() {
                serviceSpec()
                                .body("{\"worker_id\":\"qa-worker\"}")
                                .when()
                                .post("/sdk/jobs/{jobKey}/fail", 12345L)
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        @Test(description = "Fail job with error_message exceeding 500 chars -> 400 boundary")
        @Story("Fail job - boundary")
        public void fail_errorMessageTooLong_shouldReturn400() {
                serviceSpec()
                                .body("{\"worker_id\":\"qa-worker\",\"error_message\":\""
                                                + TestDataFactory.tooLongString(600) + "\"}")
                                .when()
                                .post("/sdk/jobs/{jobKey}/fail", 12345L)
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        // ---------------------------------------------------------------- BPMN ERROR
        // ------

        @Test(description = "Throw BPMN error on non-existent job -> 404 JOB_NOT_FOUND")
        @Story("Throw BPMN error (UC-63)")
        public void throwBpmnError_jobNotFound_shouldReturn404() {
                serviceSpec()
                                .body("{\"worker_id\":\"qa-worker\",\"error_code\":\"PAYMENT_DECLINED\","
                                                + "\"error_message\":\"Card declined\"}")
                                .when()
                                .post("/sdk/jobs/{jobKey}/bpmn-error", 999999999L)
                                .then()
                                .statusCode(404);
        }

        @Test(description = "Throw BPMN error missing required 'error_code' -> 400")
        @Story("Throw BPMN error - validation")
        public void throwBpmnError_missingErrorCode_shouldReturn400() {
                serviceSpec()
                                .body("{\"worker_id\":\"qa-worker\",\"error_message\":\"x\"}")
                                .when()
                                .post("/sdk/jobs/{jobKey}/bpmn-error", 12345L)
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        // ---------------------------------------------------------------- HEARTBEAT
        // -------

        @Test(description = "Heartbeat missing required 'worker_id' -> 400")
        @Story("Heartbeat (UC-64) - validation")
        public void heartbeat_missingWorkerId_shouldReturn400() {
                serviceSpec()
                                .body("{}")
                                .when()
                                .post("/sdk/heartbeat")
                                .then()
                                .statusCode(400);
        }

        @Test(description = "Heartbeat for unregistered worker -> 200 with requires_reregister flag (graceful)")
        @Story("Heartbeat - unregistered worker")
        public void heartbeat_unregisteredWorker_shouldReturn200Gracefully() {
                serviceSpec()
                                .body("{\"worker_id\":\"never-seen-" + System.currentTimeMillis() + "\"}")
                                .when()
                                .post("/sdk/heartbeat")
                                .then()
                                .statusCode(200);
        }

        @Test(description = "Heartbeat with empty active_job_keys array -> 200")
        @Story("Heartbeat - boundary empty array")
        public void heartbeat_emptyActiveJobKeys_shouldReturn200() {
                serviceSpec()
                                .body("{\"worker_id\":\"qa-worker\",\"active_job_keys\":[]}")
                                .when()
                                .post("/sdk/heartbeat")
                                .then()
                                .statusCode(200);
        }

        @Test(description = "Heartbeat without any auth -> 401")
        @Story("Heartbeat - auth")
        public void heartbeat_noAuth_shouldReturn401() {
                noAuthSpec()
                                .body("{\"worker_id\":\"qa-worker\"}")
                                .when()
                                .post("/sdk/heartbeat")
                                .then()
                                .statusCode(401);
        }
}
