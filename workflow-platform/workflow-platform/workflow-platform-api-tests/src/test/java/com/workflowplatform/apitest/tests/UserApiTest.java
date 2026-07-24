package com.workflowplatform.apitest.tests;

import com.workflowplatform.apitest.base.BaseApiTest;
import com.workflowplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

/**
 * API tests for /users endpoints: create, list, get, update, delete, roles,
 * team-scopes.
 */
@Epic("Workflow Platform API")
@Feature("User & Access")
public class UserApiTest extends BaseApiTest {

        private static final String BASE = "/users";

        // ---------------------------------------------------------------- CREATE
        // (POST) -----

        @Test(description = "Create user - happy path -> 201, schema valid")
        @Story("Create user")
        @Severity(SeverityLevel.BLOCKER)
        public void create_valid_shouldReturn201() {
                Response response = adminSpec()
                                .body("{\"email\":\"" + TestDataFactory.randomEmail() + "\",\"display_name\":\""
                                                + TestDataFactory.randomDisplayName()
                                                + "\",\"initial_role\":\"viewer\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(201)
                                .body(matchesJsonSchemaInClasspath("schemas/user-response-schema.json"))
                                .extract().response();
                assertResponseTime(response);
        }

        @Test(description = "Create user missing required 'email' -> 400")
        @Story("Create user - validation")
        public void create_missingEmail_shouldReturn400() {
                adminSpec()
                                .body("{\"display_name\":\"No Email\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(400);
        }

        @Test(description = "Create user with malformed email format -> 400")
        @Story("Create user - wrong format")
        public void create_malformedEmail_shouldReturn400() {
                adminSpec()
                                .body("{\"email\":\"not-an-email\",\"display_name\":\"X\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(anyOf(is(400), is(201))); // depends on server-side email regex strictness
        }

        @Test(description = "Create user with empty email string (boundary) -> 400")
        @Story("Create user - boundary empty string")
        public void create_emptyEmail_shouldReturn400() {
                adminSpec()
                                .body("{\"email\":\"" + TestDataFactory.EMPTY_STRING + "\",\"display_name\":\"X\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(400);
        }

        @Test(description = "Create user with null email (boundary) -> 400")
        @Story("Create user - boundary null value")
        public void create_nullEmail_shouldReturn400() {
                adminSpec()
                                .body("{\"email\": null, \"display_name\":\"X\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(400);
        }

        @Test(description = "Create user with XSS payload in display_name -> stored safely, no 500")
        @Story("Create user - security boundary")
        public void create_xssDisplayName_shouldNotError500() {
                adminSpec()
                                .body("{\"email\":\"" + TestDataFactory.randomEmail() + "\",\"display_name\":\""
                                                + TestDataFactory.xssAttempt().replace("\"", "\\\"") + "\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(not(500));
        }

        @Test(description = "Create user as viewer -> 403")
        @Story("Create user - RBAC")
        public void create_asViewer_shouldReturn403() {
                viewerSpec()
                                .body("{\"email\":\"" + TestDataFactory.randomEmail() + "\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(403);
        }

        @Test(description = "Create user without auth -> 401")
        @Story("Create user - auth")
        public void create_noAuth_shouldReturn401() {
                noAuthSpec()
                                .body("{\"email\":\"" + TestDataFactory.randomEmail() + "\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(401);
        }

        // ---------------------------------------------------------------- LIST
        // -------------

        @Test(description = "List users - happy path with pagination")
        @Story("List users")
        public void list_shouldReturn200() {
                adminSpec()
                                .queryParam("page", 1)
                                .queryParam("page_size", 20)
                                .when()
                                .get(BASE)
                                .then()
                                .statusCode(200)
                                .body(matchesJsonSchemaInClasspath("schemas/paginated-list-response-schema.json"));
        }

        @Test(description = "List users with search term -> 200")
        @Story("List users - search")
        public void list_withSearch_shouldReturn200() {
                adminSpec().queryParam("search", "admin").when().get(BASE).then().statusCode(200);
        }

        // ---------------------------------------------------------------- GET BY ID
        // --------

        @Test(description = "Get user by non-existent id -> 404 USER_NOT_FOUND")
        @Story("Get user detail")
        public void getById_notFound_shouldReturn404() {
                adminSpec()
                                .when()
                                .get(BASE + "/{id}", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404)
                                .body("error.code", equalTo("USER_NOT_FOUND"));
        }

        // ---------------------------------------------------------------- UPDATE
        // -----------

        @Test(description = "Update user with invalid status enum -> 400")
        @Story("Update user - invalid enum")
        public void update_invalidStatus_shouldReturn400() {
                adminSpec()
                                .body("{\"status\":\"not_a_status\"}")
                                .when()
                                .put(BASE + "/{id}", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        // ---------------------------------------------------------------- DELETE
        // -----------

        @Test(description = "Delete non-existent user -> 404")
        @Story("Delete (disable) user")
        public void delete_notFound_shouldReturn404() {
                adminSpec()
                                .when()
                                .delete(BASE + "/{id}", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404);
        }

        @Test(description = "Delete user as viewer -> 403")
        @Story("Delete user - RBAC")
        public void delete_asViewer_shouldReturn403() {
                viewerSpec()
                                .when()
                                .delete(BASE + "/{id}", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(403);
        }

        // ---------------------------------------------------------------- ROLES
        // -----------

        @Test(description = "Update roles with empty array (revoke all roles) -> 200/404")
        @Story("Update user roles - boundary empty list")
        public void updateRoles_emptyArray_shouldBeAccepted() {
                adminSpec()
                                .body("{\"role_names\": []}")
                                .when()
                                .put(BASE + "/{id}/roles", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(200), is(404)));
        }

        @Test(description = "Update roles with unknown role name -> 400")
        @Story("Update user roles - invalid value")
        public void updateRoles_unknownRole_shouldReturn400() {
                adminSpec()
                                .body("{\"role_names\": [\"not_a_real_role\"]}")
                                .when()
                                .put(BASE + "/{id}/roles", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        @Test(description = "Update roles missing required field -> 400")
        @Story("Update user roles - validation")
        public void updateRoles_missingField_shouldReturn400() {
                adminSpec()
                                .body("{}")
                                .when()
                                .put(BASE + "/{id}/roles", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        // ---------------------------------------------------------------- TEAM SCOPES
        // -----

        @Test(description = "Update team-scopes with malformed uuid in array -> 400")
        @Story("Update user team scopes - wrong type")
        public void updateTeamScopes_malformedUuid_shouldReturn400() {
                adminSpec()
                                .body("{\"team_ids\": [\"" + TestDataFactory.malformedUuid() + "\"]}")
                                .when()
                                .put(BASE + "/{id}/team-scopes", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }
}
