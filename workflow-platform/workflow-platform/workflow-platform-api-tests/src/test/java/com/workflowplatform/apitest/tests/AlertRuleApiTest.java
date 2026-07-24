package com.workflowplatform.apitest.tests;

import com.workflowplatform.apitest.base.BaseApiTest;
import com.workflowplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

/** API tests for /alert-rules endpoints (CRUD). */
@Epic("Workflow Platform API")
@Feature("Alert Rule")
public class AlertRuleApiTest extends BaseApiTest {

        private static final String BASE = "/alert-rules";

        @Test(description = "Create alert rule referencing unknown notification channel -> 400")
        @Story("Create alert rule - validation")
        public void create_unknownChannel_shouldReturn400() {
                adminSpec()
                                .body("{\"name\":\"QA Rule\",\"metric_type\":\"incident_count\",\"threshold_operator\":\">\","
                                                + "\"threshold_value\":10,\"window_minutes\":5,\"notification_channel_id\":\""
                                                + TestDataFactory.nonExistentId() + "\",\"owner_team_id\":\""
                                                + TestDataFactory.nonExistentId() + "\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        @Test(description = "Create alert rule missing required 'metric_type' -> 400")
        @Story("Create alert rule - missing required field")
        public void create_missingMetricType_shouldReturn400() {
                adminSpec()
                                .body("{\"name\":\"QA Rule\",\"threshold_operator\":\">\",\"threshold_value\":10}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(400);
        }

        @Test(description = "List alert rules - happy path")
        @Story("List alert rules")
        public void list_shouldReturn200() {
                adminSpec().when().get(BASE).then().statusCode(200);
        }

        @Test(description = "Update non-existent alert rule -> 404")
        @Story("Update alert rule")
        public void update_notFound_shouldReturn404() {
                adminSpec()
                                .body("{\"name\":\"X\",\"metric_type\":\"incident_count\",\"threshold_operator\":\">\","
                                                + "\"threshold_value\":5,\"window_minutes\":5,\"notification_channel_id\":\""
                                                + TestDataFactory.nonExistentId() + "\"}")
                                .when()
                                .put(BASE + "/{id}", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404);
        }

        @Test(description = "Delete non-existent alert rule -> 404")
        @Story("Delete alert rule")
        public void delete_notFound_shouldReturn404() {
                adminSpec()
                                .when()
                                .delete(BASE + "/{id}", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404);
        }

        @Test(description = "Create alert rule as viewer -> 403")
        @Story("Create alert rule - RBAC")
        public void create_asViewer_shouldReturn403() {
                viewerSpec()
                                .body("{\"name\":\"X\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(403);
        }
}
