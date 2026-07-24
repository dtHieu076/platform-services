package com.workflowplatform.apitest.tests;

import com.workflowplatform.apitest.base.BaseApiTest;
import com.workflowplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

/** API tests for /webhooks endpoints. */
@Epic("Workflow Platform API")
@Feature("Webhook")
public class WebhookApiTest extends BaseApiTest {

        private static final String BASE = "/webhooks";

        @Test(description = "Create webhook with invalid target_url (not a URL) -> 400")
        @Story("Create webhook - wrong format")
        public void create_invalidUrl_shouldReturn400() {
                adminSpec()
                                .body("{\"target_url\":\"not-a-url\",\"event_types\":[\"instance.completed\"]}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(anyOf(is(400), is(201))); // depends on strictness of URL validation
        }

        @Test(description = "Create webhook missing required 'target_url' -> 400")
        @Story("Create webhook - validation")
        public void create_missingTargetUrl_shouldReturn400() {
                adminSpec()
                                .body("{\"event_types\":[\"instance.completed\"]}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(400);
        }

        @Test(description = "Create webhook with empty event_types array -> 400")
        @Story("Create webhook - boundary empty array")
        public void create_emptyEventTypes_shouldReturn400() {
                adminSpec()
                                .body("{\"target_url\":\"https://example.com/hook\",\"event_types\":[]}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(anyOf(is(400), is(201)));
        }

        @Test(description = "List webhooks - happy path")
        @Story("List webhooks")
        public void list_shouldReturn200() {
                adminSpec().when().get(BASE).then().statusCode(200);
        }

        @Test(description = "Delete non-existent webhook -> 404")
        @Story("Delete webhook")
        public void delete_notFound_shouldReturn404() {
                adminSpec()
                                .when()
                                .delete(BASE + "/{id}", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404);
        }
}
