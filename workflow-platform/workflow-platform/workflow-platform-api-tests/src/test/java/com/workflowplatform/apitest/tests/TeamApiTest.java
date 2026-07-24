package com.workflowplatform.apitest.tests;

import com.workflowplatform.apitest.base.BaseApiTest;
import com.workflowplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.Test;
import java.util.Map;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

@Epic("Workflow Platform API")
@Feature("Team Management")
public class TeamApiTest extends BaseApiTest {

    private static final String BASE = "/teams";

    @Test(description = "Create team - happy path -> 201")
    @Story("Create team")
    @Severity(SeverityLevel.BLOCKER)
    public void createTeam_happyPath_shouldReturn201() {
        String teamName = "team-" + System.currentTimeMillis();
        Response response = adminSpec()
                .body(Map.of("name", teamName, "displayName", "Engineering Team", "description", "Platform core developers"))
                .when()
                .post(BASE)
                .then()
                .statusCode(201)
                .body("success", equalTo(true))
                .body("data.name", equalTo(teamName))
                .body("data.id", notNullValue())
                .extract().response();
        assertResponseTime(response);
    }

    @Test(description = "Create team missing required displayName -> 400")
    @Story("Create team - validation")
    public void createTeam_missingDisplayName_shouldReturn400() {
        adminSpec()
                .body(Map.of("name", "engineering-" + System.currentTimeMillis()))
                .when()
                .post(BASE)
                .then()
                .statusCode(400)
                .body("success", equalTo(false))
                .body("error.code", equalTo("VALIDATION_ERROR"));
    }

    @Test(description = "List teams - happy path -> 200")
    @Story("List teams")
    public void listTeams_shouldReturn200() {
        adminSpec()
                .when()
                .get(BASE)
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body(matchesJsonSchemaInClasspath("schemas/paginated-list-response-schema.json"));
    }

    @Test(description = "Get team by non-existent ID -> 404")
    @Story("Get team detail")
    public void getById_notFound_shouldReturn404() {
        adminSpec()
                .when()
                .get(BASE + "/{id}", TestDataFactory.nonExistentId())
                .then()
                .statusCode(404)
                .body("success", equalTo(false))
                .body("error.code", equalTo("TEAM_NOT_FOUND"));
    }

    @Test(description = "Update non-existent team -> 404")
    @Story("Update team")
    public void update_notFound_shouldReturn404() {
        adminSpec()
                .body(Map.of("displayName", "Updated Name"))
                .when()
                .put(BASE + "/{id}", TestDataFactory.nonExistentId())
                .then()
                .statusCode(404);
    }

    @Test(description = "Delete non-existent team -> 404")
    @Story("Delete team")
    public void delete_notFound_shouldReturn404() {
        adminSpec()
                .when()
                .delete(BASE + "/{id}", TestDataFactory.nonExistentId())
                .then()
                .statusCode(404);
    }

    @Test(description = "Create team as viewer -> 403")
    @Story("Create team - RBAC")
    public void create_asViewer_shouldReturn403() {
        viewerSpec()
                .body(Map.of("name", TestDataFactory.randomTeamName(), "displayName", "Viewer Team"))
                .when()
                .post(BASE)
                .then()
                .statusCode(403);
    }
}
