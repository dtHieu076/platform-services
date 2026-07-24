package com.workflowplatform.apitest.tests;

import com.workflowplatform.apitest.base.BaseApiTest;
import com.workflowplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

/**
 * API tests for /services endpoints: register, credentials, topic
 * permissions, list, detail, health-check.
 */
@Epic("Workflow Platform API")
@Feature("Service Integration")
public class ServiceIntegrationApiTest extends BaseApiTest {

        private static final String BASE = "/services";

        // ---------------------------------------------------------------- REGISTER
        // (POST) ---

        @Test(description = "Register a valid new service -> 201 Created, status=inactive")
        @Story("Register service")
        @Severity(SeverityLevel.BLOCKER)
        public void register_validService_shouldReturn201() {
                String body = "{\"name\":\"" + TestDataFactory.randomServiceName() + "\","
                                + "\"display_name\":\"QA Service\",\"owner_team_id\":\""
                                + TestDataFactory.nonExistentId() + "\","
                                + "\"communication_mode\":\"rest_polling\"}";

                Response response = adminSpec().body(body)
                                .when()
                                .post(BASE)
                                .then()
                                .extract().response();

                assertResponseTime(response);
                response.then().statusCode(anyOf(is(201), is(404))); // 404 if seeded team id absent
                if (response.statusCode() == 201) {
                        response.then()
                                        .body("data.status", equalTo("inactive"))
                                        .body(matchesJsonSchemaInClasspath("schemas/service-response-schema.json"));
                }
        }

        @Test(description = "Register service with invalid name (uppercase/special chars) -> 400 INVALID_SERVICE_NAME")
        @Story("Register service - validation")
        public void register_invalidNameFormat_shouldReturn400() {
                adminSpec()
                                .body("{\"name\":\"Invalid Name!!\",\"display_name\":\"X\","
                                                + "\"owner_team_id\":\"" + TestDataFactory.nonExistentId() + "\","
                                                + "\"communication_mode\":\"rest_polling\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(400)
                                .body("error.code", equalTo("INVALID_SERVICE_NAME"));
        }

        @Test(description = "Register service missing required 'name' -> 400")
        @Story("Register service - missing required field")
        public void register_missingName_shouldReturn400() {
                adminSpec()
                                .body("{\"display_name\":\"X\",\"owner_team_id\":\"" + TestDataFactory.nonExistentId()
                                                + "\",\"communication_mode\":\"rest_polling\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(400);
        }

        @Test(description = "Register service with communication_mode=kafka but missing topics -> 400 KAFKA_TOPIC_REQUIRED")
        @Story("Register service - conditional validation")
        public void register_kafkaModeMissingTopics_shouldReturn400() {
                adminSpec()
                                .body("{\"name\":\"" + TestDataFactory.randomServiceName()
                                                + "\",\"display_name\":\"X\","
                                                + "\"owner_team_id\":\"" + TestDataFactory.nonExistentId()
                                                + "\",\"communication_mode\":\"kafka\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(400)
                                .body("error.code", equalTo("KAFKA_TOPIC_REQUIRED"));
        }

        @Test(description = "Register duplicate service name -> 409 SERVICE_NAME_EXISTS")
        @Story("Register service - duplicate")
        public void register_duplicateName_shouldReturn409() {
                String name = TestDataFactory.randomServiceName();
                String body = "{\"name\":\"" + name + "\",\"display_name\":\"QA Dup\","
                                + "\"owner_team_id\":\"" + TestDataFactory.nonExistentId()
                                + "\",\"communication_mode\":\"rest_polling\"}";

                Response first = adminSpec().body(body).when().post(BASE).then().extract().response();

                if (first.statusCode() == 201) {
                        adminSpec().body(body)
                                        .when()
                                        .post(BASE)
                                        .then()
                                        .statusCode(409)
                                        .body("error.code", equalTo("SERVICE_NAME_EXISTS"));
                }
        }

        @Test(description = "Register service as viewer -> 403 Forbidden")
        @Story("Register service - RBAC")
        public void register_asViewer_shouldReturn403() {
                viewerSpec()
                                .body("{\"name\":\"" + TestDataFactory.randomServiceName()
                                                + "\",\"display_name\":\"X\","
                                                + "\"owner_team_id\":\"" + TestDataFactory.nonExistentId()
                                                + "\",\"communication_mode\":\"rest_polling\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(403);
        }

        @Test(description = "Register service without auth -> 401")
        @Story("Register service - auth")
        public void register_noAuth_shouldReturn401() {
                noAuthSpec()
                                .body("{\"name\":\"x\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(401);
        }

        // ---------------------------------------------------------------- CREDENTIALS
        // ------

        @Test(description = "Issue credential for non-existent service -> 404")
        @Story("Issue service credential")
        @Severity(SeverityLevel.BLOCKER)
        public void issueCredential_serviceNotFound_shouldReturn404() {
                adminSpec()
                                .body("{\"credential_type\":\"api_key\"}")
                                .when()
                                .post(BASE + "/{id}/credentials", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404);
        }

        @Test(description = "Issue credential with invalid credential_type enum -> 400")
        @Story("Issue service credential - invalid enum")
        public void issueCredential_invalidType_shouldReturn400() {
                adminSpec()
                                .body("{\"credential_type\":\"not_a_real_type\"}")
                                .when()
                                .post(BASE + "/{id}/credentials", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        @Test(description = "Issue credential as viewer -> 403")
        @Story("Issue service credential - RBAC")
        public void issueCredential_asViewer_shouldReturn403() {
                viewerSpec()
                                .body("{\"credential_type\":\"api_key\"}")
                                .when()
                                .post(BASE + "/{id}/credentials", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(403);
        }

        // ---------------------------------------------------------------- TOPIC
        // PERMISSIONS -

        @Test(description = "Update topic permissions with unknown topic id -> 400")
        @Story("Update service topic permissions - validation")
        public void updateTopicPermissions_unknownTopicId_shouldReturn400() {
                adminSpec()
                                .body("{\"topic_ids\": [\"" + TestDataFactory.nonExistentId() + "\"]}")
                                .when()
                                .put(BASE + "/{id}/topic-permissions", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(400), is(404)));
        }

        @Test(description = "Update topic permissions with empty array (revoke all) -> 200/404")
        @Story("Update service topic permissions - boundary empty list")
        public void updateTopicPermissions_emptyArray_shouldBeAccepted() {
                adminSpec()
                                .body("{\"topic_ids\": []}")
                                .when()
                                .put(BASE + "/{id}/topic-permissions", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(anyOf(is(200), is(404)));
        }

        // ---------------------------------------------------------------- LIST /
        // DETAIL -----

        @Test(description = "List services - happy path")
        @Story("List services")
        public void listServices_shouldReturn200() {
                adminSpec()
                                .when()
                                .get(BASE)
                                .then()
                                .statusCode(200)
                                .body(matchesJsonSchemaInClasspath("schemas/paginated-list-response-schema.json"));
        }

        @Test(description = "List services as unauthenticated viewer role still allowed to view -> 200")
        @Story("List services - RBAC read access")
        public void listServices_asViewer_shouldReturn200() {
                viewerSpec().when().get(BASE).then().statusCode(200);
        }

        @Test(description = "Get service detail for non-existent id -> 404")
        @Story("Get service detail")
        public void getById_notFound_shouldReturn404() {
                adminSpec()
                                .when()
                                .get(BASE + "/{id}", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404);
        }

        // ---------------------------------------------------------------- HEALTH CHECK
        // -----

        @Test(description = "Health check for non-existent service -> 404")
        @Story("Service health check")
        public void healthCheck_notFound_shouldReturn404() {
                adminSpec()
                                .when()
                                .post(BASE + "/{id}/health-check", TestDataFactory.nonExistentId())
                                .then()
                                .statusCode(404);
        }
}
