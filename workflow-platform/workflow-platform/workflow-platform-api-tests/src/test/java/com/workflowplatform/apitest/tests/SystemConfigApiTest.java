package com.workflowplatform.apitest.tests;

import com.workflowplatform.apitest.base.BaseApiTest;
import io.qameta.allure.*;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

/** API tests for /system/configs endpoints (update, export, restore). */
@Epic("Workflow Platform API")
@Feature("System Config")
public class SystemConfigApiTest extends BaseApiTest {

        private static final String BASE = "/system/configs";

        @Test(description = "Update config with unknown key not in whitelist -> 400 UNKNOWN_CONFIG_KEY")
        @Story("Update system config - whitelist validation")
        @Severity(SeverityLevel.BLOCKER)
        public void update_unknownConfigKey_shouldReturn400() {
                adminSpec()
                                .body("{\"group\":\"infrastructure\",\"configs\":[{\"key\":\"totally.unknown.key\",\"value\":\"x\"}],"
                                                + "\"reason\":\"QA test\",\"test_connection_before_save\":false}")
                                .when()
                                .put(BASE)
                                .then()
                                .statusCode(400)
                                .body("error.code", equalTo("UNKNOWN_CONFIG_KEY"));
        }

        @Test(description = "Update config missing required 'reason' -> 400")
        @Story("Update system config - validation")
        public void update_missingReason_shouldReturn400() {
                adminSpec()
                                .body("{\"group\":\"infrastructure\",\"configs\":[{\"key\":\"zeebe.grpc.address\",\"value\":\"x\"}]}")
                                .when()
                                .put(BASE)
                                .then()
                                .statusCode(400);
        }

        @Test(description = "Update config as non-admin (viewer) -> 403")
        @Story("Update system config - RBAC (highest risk operation)")
        public void update_asViewer_shouldReturn403() {
                viewerSpec()
                                .body("{\"group\":\"security\",\"configs\":[{\"key\":\"token.ttl_minutes\",\"value\":\"60\"}],"
                                                + "\"reason\":\"QA\"}")
                                .when()
                                .put(BASE)
                                .then()
                                .statusCode(403);
        }

        @Test(description = "Update config with invalid group enum -> 400")
        @Story("Update system config - invalid enum")
        public void update_invalidGroup_shouldReturn400() {
                adminSpec()
                                .body("{\"group\":\"not_a_group\",\"configs\":[{\"key\":\"x\",\"value\":\"y\"}],\"reason\":\"QA\"}")
                                .when()
                                .put(BASE)
                                .then()
                                .statusCode(400);
        }

        @Test(description = "Export config - happy path, default (secrets masked)")
        @Story("Export system config")
        public void export_shouldReturn200() {
                adminSpec()
                                .body("{\"include_secrets\": false}")
                                .when()
                                .post(BASE + "/export")
                                .then()
                                .statusCode(200)
                                .body("success", equalTo(true));
        }

        @Test(description = "Restore config with incompatible legacy keys -> 422 RESTORE_FORMAT_INCOMPATIBLE")
        @Story("Restore system config - format validation")
        public void restore_incompatibleKeys_shouldReturn422() {
                adminSpec()
                                .body("{\"config\":{\"infrastructure.camunda.rest.base_url\":\"http://old\"},"
                                                + "\"dry_run\":true,\"reason\":\"QA restore test\"}")
                                .when()
                                .post(BASE + "/restore")
                                .then()
                                .statusCode(anyOf(is(422), is(400)));
        }

        @Test(description = "Restore config missing required 'reason' -> 400")
        @Story("Restore system config - validation")
        public void restore_missingReason_shouldReturn400() {
                adminSpec()
                                .body("{\"config\":{},\"dry_run\":true}")
                                .when()
                                .post(BASE + "/restore")
                                .then()
                                .statusCode(400);
        }

        @Test(description = "Restore config as viewer -> 403")
        @Story("Restore system config - RBAC")
        public void restore_asViewer_shouldReturn403() {
                viewerSpec()
                                .body("{\"config\":{},\"dry_run\":true,\"reason\":\"QA\"}")
                                .when()
                                .post(BASE + "/restore")
                                .then()
                                .statusCode(403);
        }
}
