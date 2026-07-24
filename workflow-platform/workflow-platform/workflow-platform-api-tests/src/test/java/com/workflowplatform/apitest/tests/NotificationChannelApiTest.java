package com.workflowplatform.apitest.tests;

import com.workflowplatform.apitest.base.BaseApiTest;
import com.workflowplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.Test;
import java.util.Map;
import static org.hamcrest.Matchers.*;

@Epic("Workflow Platform API")
@Feature("Notification Channel")
public class NotificationChannelApiTest extends BaseApiTest {

    private static final String BASE = "/notification-channels";

    @Test(description = "Create notification channel - happy path -> 201")
    @Story("Create notification channel")
    @Severity(SeverityLevel.BLOCKER)
    public void createChannel_happyPath_shouldReturn201() {
        Response response = adminSpec()
                .body(Map.of(
                        "name", "Slack QA Channel",
                        "type", "slack",
                        "config", Map.of("url", "https://hooks.slack.com/services/test/url")
                ))
                .when()
                .post(BASE)
                .then()
                .statusCode(201)
                .body("success", equalTo(true))
                .body("data.name", equalTo("Slack QA Channel"))
                .body("data.id", notNullValue())
                .extract().response();
        assertResponseTime(response);
    }

    @Test(description = "Create channel missing required config -> 400")
    @Story("Create notification channel - validation")
    public void createChannel_missingConfig_shouldReturn400() {
        adminSpec()
                .body(Map.of("name", "Slack Missing Config", "type", "slack"))
                .when()
                .post(BASE)
                .then()
                .statusCode(400)
                .body("success", equalTo(false))
                .body("error.code", equalTo("VALIDATION_ERROR"));
    }

    @Test(description = "List notification channels - happy path -> 200")
    @Story("List notification channels")
    public void listChannels_shouldReturn200() {
        adminSpec()
                .when()
                .get(BASE)
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("data", instanceOf(java.util.List.class));
    }

    @Test(description = "Test connection on non-existent channel -> 404")
    @Story("Test notification channel connection")
    public void testConnection_notFound_shouldReturn404() {
        adminSpec()
                .when()
                .post(BASE + "/{id}/test", TestDataFactory.nonExistentId())
                .then()
                .statusCode(404);
    }

    @Test(description = "Create notification channel as viewer -> 403")
    @Story("Create notification channel - RBAC")
    public void create_asViewer_shouldReturn403() {
        viewerSpec()
                .body(Map.of("name", "Viewer Channel", "type", "email", "config", Map.of("email", "viewer@test.com")))
                .when()
                .post(BASE)
                .then()
                .statusCode(403);
    }
}
