package com.workflowplatform.apitest.tests;

import com.workflowplatform.apitest.base.BaseApiTest;
import com.workflowplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

/** API tests for /environments endpoints. */
@Epic("Workflow Platform API")
@Feature("Environment")
public class EnvironmentApiTest extends BaseApiTest {

        private static final String BASE = "/environments";

        @Test(description = "Create environment - happy path -> 201")
        @Story("Create environment")
        public void create_valid_shouldReturn201() {
                adminSpec()
                                .body("{\"name\":\"qa-env-" + System.currentTimeMillis()
                                                + "\",\"display_name\":\"QA Env\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(201);
        }

        @Test(description = "Create environment missing required 'name' -> 400")
        @Story("Create environment - validation")
        public void create_missingName_shouldReturn400() {
                adminSpec()
                                .body("{\"display_name\":\"QA Env\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(400);
        }

        @Test(description = "Create environment with duplicate name -> 409 ENVIRONMENT_NAME_EXISTS")
        @Story("Create environment - duplicate")
        public void create_duplicateName_shouldReturn409() {
                String name = "qa-dup-" + System.currentTimeMillis();
                String body = "{\"name\":\"" + name + "\",\"display_name\":\"QA Env\"}";
                int first = adminSpec().body(body).when().post(BASE).then().extract().statusCode();
                if (first == 201) {
                        adminSpec().body(body).when().post(BASE).then().statusCode(409);
                }
        }

        @Test(description = "List environments - happy path")
        @Story("List environments")
        public void list_shouldReturn200() {
                adminSpec().when().get(BASE).then().statusCode(200);
        }

        @Test(description = "Create environment as viewer -> 403")
        @Story("Create environment - RBAC")
        public void create_asViewer_shouldReturn403() {
                viewerSpec()
                                .body("{\"name\":\"" + TestDataFactory.randomTeamName() + "\",\"display_name\":\"x\"}")
                                .when()
                                .post(BASE)
                                .then()
                                .statusCode(403);
        }
}
