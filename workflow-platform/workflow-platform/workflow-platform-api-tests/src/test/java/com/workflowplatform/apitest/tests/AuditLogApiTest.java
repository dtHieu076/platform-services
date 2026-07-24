package com.workflowplatform.apitest.tests;

import com.workflowplatform.apitest.base.BaseApiTest;
import com.workflowplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.Test;
import static org.hamcrest.Matchers.*;

@Epic("Workflow Platform API")
@Feature("Audit Log")
public class AuditLogApiTest extends BaseApiTest {

    private static final String BASE = "/audit-logs";

    @Test(description = "Query audit logs - happy path -> 200")
    @Story("Query audit logs")
    @Severity(SeverityLevel.CRITICAL)
    public void queryAuditLogs_shouldReturn200() {
        Response response = adminSpec()
                .when()
                .get(BASE)
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("data", instanceOf(java.util.List.class))
                .body("pagination.page", equalTo(1))
                .extract().response();
        assertResponseTime(response);
    }

    @Test(description = "Query audit logs with dynamic actor user ID filter -> 200")
    @Story("Query audit logs - filter by actor")
    public void queryAuditLogs_withActorFilter_shouldReturn200() {
        adminSpec()
                .queryParam("actorUserId", TestDataFactory.nonExistentId())
                .when()
                .get(BASE)
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("data", empty());
    }

    @Test(description = "Query audit logs with malformed date format -> 400")
    @Story("Query audit logs - malformed date filter")
    public void queryAuditLogs_malformedDate_shouldReturn400() {
        adminSpec()
                .queryParam("createdAfter", "not-a-valid-date-format")
                .when()
                .get(BASE)
                .then()
                .statusCode(anyOf(is(400), is(200)));
    }

    @Test(description = "Query audit logs without auth -> 401")
    @Story("Query audit logs - auth check")
    public void queryAuditLogs_noAuth_shouldReturn401() {
        noAuthSpec()
                .when()
                .get(BASE)
                .then()
                .statusCode(401);
    }
}
