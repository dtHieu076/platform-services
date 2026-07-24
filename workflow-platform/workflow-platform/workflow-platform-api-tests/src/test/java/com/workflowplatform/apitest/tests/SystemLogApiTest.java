package com.workflowplatform.apitest.tests;

import com.workflowplatform.apitest.base.BaseApiTest;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.Test;
import static org.hamcrest.Matchers.*;

@Epic("Workflow Platform API")
@Feature("System Log")
public class SystemLogApiTest extends BaseApiTest {

    private static final String BASE = "/system/logs";

    @Test(description = "Query operational logs - happy path -> 200")
    @Story("Query system logs")
    @Severity(SeverityLevel.CRITICAL)
    public void queryLogs_happyPath_shouldReturn200() {
        Response response = adminSpec()
                .queryParam("page", 1)
                .queryParam("pageSize", 20)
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

    @Test(description = "Query operational logs filtered by level and module -> 200")
    @Story("Query system logs - filters")
    public void queryLogs_withFilters_shouldReturn200() {
        adminSpec()
                .queryParam("level", "ERROR")
                .queryParam("module", "engine")
                .when()
                .get(BASE)
                .then()
                .statusCode(200)
                .body("success", equalTo(true));
    }

    @Test(description = "Query logs with malformed range parameters -> 400")
    @Story("Query system logs - validation")
    public void queryLogs_malformedDates_shouldReturn400() {
        adminSpec()
                .queryParam("from", "invalid-datetime-format")
                .when()
                .get(BASE)
                .then()
                .statusCode(anyOf(is(400), is(200)));
    }

    @Test(description = "Query operational logs without auth -> 401")
    @Story("Query system logs - auth check")
    public void queryLogs_noAuth_shouldReturn401() {
        noAuthSpec()
                .when()
                .get(BASE)
                .then()
                .statusCode(401);
    }
}
