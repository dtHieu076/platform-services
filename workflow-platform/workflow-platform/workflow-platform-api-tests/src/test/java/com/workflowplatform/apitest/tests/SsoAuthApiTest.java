package com.workflowplatform.apitest.tests;

import com.workflowplatform.apitest.base.BaseApiTest;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.Test;
import java.util.Map;
import static org.hamcrest.Matchers.*;

@Epic("Workflow Platform API")
@Feature("Authentication & Access")
public class SsoAuthApiTest extends BaseApiTest {

    private static final String CONFIG_BASE = "/auth/sso/config";
    private static final String TEST_CONN_BASE = "/auth/sso/test-connection";

    @Test(description = "Configure SSO settings - happy path -> 200")
    @Story("SSO Configuration")
    @Severity(SeverityLevel.BLOCKER)
    public void configureSso_happyPath_shouldReturn200() {
        Response response = adminSpec()
                .body(Map.of(
                        "provider", "oidc",
                        "issuerUrl", "https://keycloak.internal/auth/realms/workflow",
                        "clientId", "workflow-platform-client",
                        "clientSecret", "some-client-secret-key",
                        "enabled", true
                ))
                .when()
                .post(CONFIG_BASE)
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("data.configured", equalTo(true))
                .body("data.issuerUrl", notNullValue())
                .extract().response();
        assertResponseTime(response);
    }

    @Test(description = "Configure SSO missing required issuerUrl -> 400")
    @Story("SSO Configuration - validation")
    public void configureSso_missingIssuerUrl_shouldReturn400() {
        adminSpec()
                .body(Map.of(
                        "provider", "oidc",
                        "clientId", "workflow-platform-client",
                        "clientSecret", "some-client-secret-key",
                        "enabled", true
                ))
                .when()
                .post(CONFIG_BASE)
                .then()
                .statusCode(400)
                .body("success", equalTo(false))
                .body("error.code", equalTo("VALIDATION_ERROR"));
    }

    @Test(description = "Configure SSO as low-privilege viewer -> 403")
    @Story("SSO Configuration - RBAC")
    public void configureSso_asViewer_shouldReturn403() {
        viewerSpec()
                .body(Map.of(
                        "provider", "oidc",
                        "issuerUrl", "https://keycloak.internal/auth/realms/workflow",
                        "clientId", "workflow-platform-client",
                        "clientSecret", "some-client-secret-key",
                        "enabled", true
                ))
                .when()
                .post(CONFIG_BASE)
                .then()
                .statusCode(403);
    }

    @Test(description = "Test SSO connection - happy path -> 200")
    @Story("SSO Connection Test")
    @Severity(SeverityLevel.CRITICAL)
    public void testSsoConnection_happyPath_shouldReturn200() {
        Response response = adminSpec()
                .body(Map.of(
                        "provider", "oidc",
                        "issuerUrl", "https://keycloak.internal/auth/realms/workflow",
                        "clientId", "workflow-platform-client",
                        "clientSecret", "some-client-secret-key",
                        "enabled", true
                ))
                .when()
                .post(TEST_CONN_BASE)
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("data.success", notNullValue())
                .body("data.message", notNullValue())
                .extract().response();
        assertResponseTime(response);
    }

    @Test(description = "Configure SSO without auth -> 401")
    @Story("SSO Configuration - auth check")
    public void configureSso_noAuth_shouldReturn401() {
        noAuthSpec()
                .body(Map.of("provider", "oidc", "issuerUrl", "https://keycloak.internal"))
                .when()
                .post(CONFIG_BASE)
                .then()
                .statusCode(401);
    }
}
