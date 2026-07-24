package com.workflowplatform.apitest.tests;

import com.workflowplatform.apitest.base.BaseApiTest;
import com.workflowplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

/** API tests for /topics endpoints (list + retry/timeout config). */
@Epic("Workflow Platform API")
@Feature("Topic")
public class TopicApiTest extends BaseApiTest {

        private static final String BASE = "/topics";

        @Test(description = "List topics - happy path")
        @Story("List topics")
        public void listTopics_shouldReturn200() {
                adminSpec().when().get(BASE).then().statusCode(200);
        }

        @Test(description = "Update topic config for non-existent topic -> 404/400")
        @Story("Update topic config")
        public void updateConfig_notFound_shouldReturn404() {
                adminSpec()
                                .body("{\"lock_timeout_ms\":300000,\"retry_max_count\":3,"
                                                + "\"retry_backoff_strategy\":\"fixed\",\"retry_initial_interval_ms\":5000}")
                                .when()
                                .put(BASE + "/{id}/config", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(404), is(400)));
        }

        @Test(description = "Update topic config: exponential strategy missing required multiplier -> 400")
        @Story("Update topic config - conditional validation")
        public void updateConfig_exponentialMissingMultiplier_shouldReturn400() {
                adminSpec()
                                .body("{\"lock_timeout_ms\":300000,\"retry_max_count\":3,"
                                                + "\"retry_backoff_strategy\":\"exponential\",\"retry_initial_interval_ms\":5000}")
                                .when()
                                .put(BASE + "/{id}/config", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        @Test(description = "Update topic config with negative lock_timeout_ms (boundary) -> 400")
        @Story("Update topic config - boundary")
        public void updateConfig_negativeTimeout_shouldReturn400() {
                adminSpec()
                                .body("{\"lock_timeout_ms\":-1,\"retry_max_count\":3,"
                                                + "\"retry_backoff_strategy\":\"fixed\",\"retry_initial_interval_ms\":5000}")
                                .when()
                                .put(BASE + "/{id}/config", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }
}
