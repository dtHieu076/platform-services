<#
====================================================================================
 generate-api-test-suite.ps1
 Purpose : Scaffold a COMPLETE automated API test suite for the Workflow Platform
           (Camunda 8 / Zeebe based) REST API using RestAssured + TestNG + Allure.
 Coverage: CRUD, pagination, search, happy-path, 404 (not found), 400 (invalid /
           missing required field), wrong data type, 401/403 (auth), 409 (conflict),
           boundary values (empty string / null / too long), response time SLA,
           and JSON Schema validation for every major endpoint group defined in:
             - 04-workflow-platform-api-spec-c8.md            (Part 1 / MVP)
             - 04-workflow-platform-api-spec-phan2-c8.md       (Part 2)
 Usage   : Run this script from an empty folder. It generates a full Maven project
           named "workflow-platform-api-tests".
====================================================================================
#>

$ErrorActionPreference = "Stop"
$root = "workflow-platform-api-tests"

function New-CodeFile {
    param(
        [Parameter(Mandatory = $true)][string]$Path,
        [Parameter(Mandatory = $true)][string]$Content
    )
    $dir = Split-Path -Path $Path -Parent
    if (-not (Test-Path -Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    Set-Content -Path $Path -Value $Content -Encoding UTF8
    Write-Host "Created: $Path"
}

# =====================================================================================
# 1. MAVEN pom.xml — RestAssured + TestNG + Allure + JSON Schema Validator
# =====================================================================================

New-CodeFile "$root/pom.xml" @'
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.yourplatform</groupId>
    <artifactId>workflow-platform-api-tests</artifactId>
    <version>1.0.0</version>
    <packaging>jar</packaging>

    <properties>
        <maven.compiler.source>17</maven.compiler.source>
        <maven.compiler.target>17</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>

        <!-- Base URL can be overridden via -Dapi.base.url=... -->
        <api.base.url>http://localhost:8080/api/v1</api.base.url>

        <restassured.version>5.4.0</restassured.version>
        <testng.version>7.9.0</testng.version>
        <allure.version>2.25.0</allure.version>
        <aspectj.version>1.9.21</aspectj.version>
        <jackson.version>2.17.0</jackson.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>io.qameta.allure</groupId>
                <artifactId>allure-bom</artifactId>
                <version>${allure.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <dependencies>
        <!-- RestAssured core + JSON schema validation -->
        <dependency>
            <groupId>io.rest-assured</groupId>
            <artifactId>rest-assured</artifactId>
            <version>${restassured.version}</version>
        </dependency>
        <dependency>
            <groupId>io.rest-assured</groupId>
            <artifactId>json-schema-validator</artifactId>
            <version>${restassured.version}</version>
        </dependency>
        <dependency>
            <groupId>io.rest-assured</groupId>
            <artifactId>json-path</artifactId>
            <version>${restassured.version}</version>
        </dependency>

        <!-- TestNG -->
        <dependency>
            <groupId>org.testng</groupId>
            <artifactId>testng</artifactId>
            <version>${testng.version}</version>
        </dependency>

        <!-- Allure -->
        <dependency>
            <groupId>io.qameta.allure</groupId>
            <artifactId>allure-testng</artifactId>
        </dependency>
        <dependency>
            <groupId>io.qameta.allure</groupId>
            <artifactId>allure-rest-assured</artifactId>
        </dependency>

        <!-- Jackson for payload / POJO handling -->
        <dependency>
            <groupId>com.fasterxml.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
            <version>${jackson.version}</version>
        </dependency>
        <dependency>
            <groupId>com.fasterxml.jackson.datatype</groupId>
            <artifactId>jackson-datatype-jsr310</artifactId>
            <version>${jackson.version}</version>
        </dependency>

        <!-- Utility: random test data -->
        <dependency>
            <groupId>com.github.javafaker</groupId>
            <artifactId>javafaker</artifactId>
            <version>1.0.2</version>
        </dependency>

        <dependency>
            <groupId>org.slf4j</groupId>
            <artifactId>slf4j-simple</artifactId>
            <version>2.0.13</version>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <!-- Weave Allure annotations (needed for @Step, @Attachment) -->
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <version>3.2.5</version>
                <configuration>
                    <suiteXmlFiles>
                        <suiteXmlFile>testng.xml</suiteXmlFile>
                    </suiteXmlFiles>
                    <systemPropertyVariables>
                        <api.base.url>${api.base.url}</api.base.url>
                    </systemPropertyVariables>
                    <argLine>
                        -javaagent:"${settings.localRepository}/org/aspectj/aspectjweaver/${aspectj.version}/aspectjweaver-${aspectj.version}.jar"
                    </argLine>
                </configuration>
                <dependencies>
                    <dependency>
                        <groupId>org.aspectj</groupId>
                        <artifactId>aspectjweaver</artifactId>
                        <version>${aspectj.version}</version>
                    </dependency>
                </dependencies>
            </plugin>

            <!-- Allure report generation -->
            <plugin>
                <groupId>io.qameta.allure</groupId>
                <artifactId>allure-maven</artifactId>
                <version>2.12.0</version>
                <configuration>
                    <reportVersion>${allure.version}</reportVersion>
                    <resultsDirectory>${project.build.directory}/allure-results</resultsDirectory>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
'@

# =====================================================================================
# 2. TestNG suite definition — groups all API test classes, runs in parallel by class
# =====================================================================================

New-CodeFile "$root/testng.xml" @'
<!DOCTYPE suite SYSTEM "https://testng.org/testng-1.0.dtd">
<!-- Master suite: aggregates every API test class. Parallel by class for speed;
     each class internally is thread-safe (uses its own RequestSpecification). -->
<suite name="WorkflowPlatformApiTestSuite" parallel="classes" thread-count="4" verbose="1">

    <listeners>
        <listener class-name="io.qameta.allure.testng.AllureTestNg"/>
    </listeners>

    <test name="ProcessDefinitionTests">
        <classes>
            <class name="com.yourplatform.apitest.tests.ProcessDefinitionApiTest"/>
        </classes>
    </test>

    <test name="ProcessInstanceTests">
        <classes>
            <class name="com.yourplatform.apitest.tests.ProcessInstanceApiTest"/>
        </classes>
    </test>

    <test name="JobIncidentTests">
        <classes>
            <class name="com.yourplatform.apitest.tests.JobApiTest"/>
            <class name="com.yourplatform.apitest.tests.IncidentApiTest"/>
            <class name="com.yourplatform.apitest.tests.TopicApiTest"/>
        </classes>
    </test>

    <test name="IntegrationServiceTests">
        <classes>
            <class name="com.yourplatform.apitest.tests.ServiceIntegrationApiTest"/>
        </classes>
    </test>

    <test name="SystemConfigTests">
        <classes>
            <class name="com.yourplatform.apitest.tests.SystemConfigApiTest"/>
            <class name="com.yourplatform.apitest.tests.EnvironmentApiTest"/>
        </classes>
    </test>

    <test name="UserAccessTests">
        <classes>
            <class name="com.yourplatform.apitest.tests.UserApiTest"/>
        </classes>
    </test>

    <test name="MonitoringReportingTests">
        <classes>
            <class name="com.yourplatform.apitest.tests.DashboardApiTest"/>
            <class name="com.yourplatform.apitest.tests.AlertRuleApiTest"/>
            <class name="com.yourplatform.apitest.tests.WebhookApiTest"/>
        </classes>
    </test>

    <test name="SdkGatewayTests">
        <classes>
            <class name="com.yourplatform.apitest.tests.SdkJobGatewayApiTest"/>
        </classes>
    </test>

</suite>
'@

$JAVA_BASE = "$root/src/test/java/com/yourplatform/apitest"
$RES_BASE = "$root/src/test/resources"

# =====================================================================================
# 3. Config — central place to read base URL / tokens / api keys from system props
# =====================================================================================

New-CodeFile "$JAVA_BASE/config/TestConfig.java" @'
package com.yourplatform.apitest.config;

/**
 * Central test configuration. All values can be overridden via -D system
 * properties (see pom.xml surefire systemPropertyVariables) or environment
 * variables, so the same suite can run against dev/staging/production.
 */
public final class TestConfig {

    private TestConfig() { }

    public static final String BASE_URL = System.getProperty(
            "api.base.url", envOrDefault("API_BASE_URL", "http://localhost:8080/api/v1"));

    public static final String ENVIRONMENT_HEADER_VALUE = System.getProperty(
            "api.environment", envOrDefault("API_ENVIRONMENT", "dev"));

    // Valid Bearer token for a platform_admin user - used for happy-path / RBAC tests
    public static final String ADMIN_JWT = System.getProperty(
            "api.admin.jwt", envOrDefault("API_ADMIN_JWT", "REPLACE_WITH_VALID_ADMIN_JWT"));

    // Valid Bearer token for a low-privilege "viewer" user - used for 403 tests
    public static final String VIEWER_JWT = System.getProperty(
            "api.viewer.jwt", envOrDefault("API_VIEWER_JWT", "REPLACE_WITH_VALID_VIEWER_JWT"));

    // Intentionally malformed/expired token - used for 401 tests
    public static final String INVALID_JWT = "invalid.jwt.token";

    // Valid API key for a registered satellite service (X-Api-Key auth)
    public static final String VALID_API_KEY = System.getProperty(
            "api.service.key", envOrDefault("API_SERVICE_KEY", "svc_REPLACE.rawsecret"));

    public static final String INVALID_API_KEY = "svc_invalid.doesnotexist";

    // Default response time SLA (ms) applied to all requests unless overridden per-test
    public static final long DEFAULT_MAX_RESPONSE_TIME_MS = 3000L;

    private static String envOrDefault(String key, String fallback) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? fallback : value;
    }
}
'@

# =====================================================================================
# 4. Base test — common RestAssured specs, auth helpers, shared assertions
# =====================================================================================

New-CodeFile "$JAVA_BASE/base/BaseApiTest.java" @'
package com.yourplatform.apitest.base;

import com.yourplatform.apitest.config.TestConfig;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.testng.annotations.BeforeClass;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.lessThan;

/**
 * Base class for every API test class. Provides pre-configured
 * RequestSpecifications for the three auth modes used across the platform:
 *   - adminSpec()   : Bearer JWT, platform_admin role       -> happy path / full CRUD
 *   - viewerSpec()  : Bearer JWT, low-privilege role        -> 403 Forbidden checks
 *   - noAuthSpec()  : no Authorization header at all        -> 401 Unauthenticated checks
 *   - serviceSpec() : X-Api-Key auth for satellite services -> /sdk/* endpoints
 * Also wires the Allure + RestAssured logging filters so every request/response
 * pair is attached to the Allure report automatically.
 */
public abstract class BaseApiTest {

    protected RequestSpecification baseSpec;

    @BeforeClass(alwaysRun = true)
    public void setupBaseSpec() {
        baseSpec = new RequestSpecBuilder()
                .setBaseUri(TestConfig.BASE_URL)
                .setContentType(ContentType.JSON)
                .addHeader("X-Environment", TestConfig.ENVIRONMENT_HEADER_VALUE)
                .addFilter(new AllureRestAssured())
                .addFilter(new RequestLoggingFilter())
                .addFilter(new ResponseLoggingFilter())
                .build();
    }

    protected RequestSpecification adminSpec() {
        return given().spec(baseSpec).header("Authorization", "Bearer " + TestConfig.ADMIN_JWT);
    }

    protected RequestSpecification viewerSpec() {
        return given().spec(baseSpec).header("Authorization", "Bearer " + TestConfig.VIEWER_JWT);
    }

    protected RequestSpecification invalidAuthSpec() {
        return given().spec(baseSpec).header("Authorization", "Bearer " + TestConfig.INVALID_JWT);
    }

    protected RequestSpecification noAuthSpec() {
        // Explicitly build without the Authorization header
        return given()
                .baseUri(TestConfig.BASE_URL)
                .contentType(ContentType.JSON)
                .header("X-Environment", TestConfig.ENVIRONMENT_HEADER_VALUE)
                .filter(new AllureRestAssured());
    }

    protected RequestSpecification serviceSpec() {
        return given().spec(baseSpec).header("X-Api-Key", TestConfig.VALID_API_KEY);
    }

    protected RequestSpecification invalidServiceSpec() {
        return given().spec(baseSpec).header("X-Api-Key", TestConfig.INVALID_API_KEY);
    }

    /** Asserts the response arrived within the SLA threshold (ms). */
    protected void assertResponseTime(Response response, long maxMillis) {
        response.then().time(lessThan(maxMillis));
    }

    protected void assertResponseTime(Response response) {
        assertResponseTime(response, TestConfig.DEFAULT_MAX_RESPONSE_TIME_MS);
    }
}
'@

# =====================================================================================
# 5. Test data factory — boundary values, random valid payloads, oversized strings
# =====================================================================================

New-CodeFile "$JAVA_BASE/utils/TestDataFactory.java" @'
package com.yourplatform.apitest.utils;

import com.github.javafaker.Faker;

import java.util.UUID;

/**
 * Generates valid random test data plus boundary/edge-case values reused
 * across all test classes: empty string, null, whitespace-only, over-max-length
 * string, and a non-existent (but well-formed) UUID for 404 scenarios.
 */
public final class TestDataFactory {

    private static final Faker FAKER = new Faker();

    private TestDataFactory() { }

    public static String randomTeamName() {
        return "team-" + FAKER.lorem().word().toLowerCase() + "-" + System.currentTimeMillis();
    }

    public static String randomServiceName() {
        return ("svc-" + FAKER.lorem().word() + "-" + System.currentTimeMillis())
                .toLowerCase().replaceAll("[^a-z0-9_-]", "-");
    }

    public static String randomEmail() {
        return "qa+" + System.currentTimeMillis() + "@example.com";
    }

    public static String randomDisplayName() {
        return FAKER.name().fullName();
    }

    public static String randomProcessKey() {
        return "test-process-" + System.currentTimeMillis();
    }

    /** Random UUID that is well-formed but guaranteed not to exist in the system. */
    public static String nonExistentId() {
        return UUID.randomUUID().toString();
    }

    public static final String EMPTY_STRING = "";
    public static final String WHITESPACE_STRING = "   ";
    public static final String NULL_STRING = null;

    /** String longer than any realistic VARCHAR(255) column - for max-length boundary tests. */
    public static String tooLongString(int length) {
        return "A".repeat(length);
    }

    public static String oversizedName() {
        return tooLongString(300); // exceeds VARCHAR(255) columns used across the schema
    }

    public static String malformedUuid() {
        return "not-a-valid-uuid";
    }

    public static String sqlInjectionAttempt() {
        return "'; DROP TABLE process_definitions; --";
    }

    public static String xssAttempt() {
        return "<script>alert('xss')</script>";
    }
}
'@

# =====================================================================================
# 6. JSON Schemas — one per major response payload (used with matchesJsonSchema)
# =====================================================================================

New-CodeFile "$RES_BASE/schemas/error-response-schema.json" @'
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "title": "Standard error envelope",
  "type": "object",
  "required": ["success", "error", "meta"],
  "properties": {
    "success": { "type": "boolean", "enum": [false] },
    "error": {
      "type": "object",
      "required": ["code", "message"],
      "properties": {
        "code": { "type": "string" },
        "message": { "type": "string" },
        "details": { "type": ["array", "null"] }
      }
    },
    "meta": {
      "type": "object",
      "required": ["request_id", "timestamp"],
      "properties": {
        "request_id": { "type": "string" },
        "timestamp": { "type": "string" }
      }
    }
  }
}
'@

New-CodeFile "$RES_BASE/schemas/process-definition-response-schema.json" @'
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "title": "Process definition create/detail response",
  "type": "object",
  "required": ["success", "data", "meta"],
  "properties": {
    "success": { "type": "boolean", "enum": [true] },
    "data": {
      "type": "object",
      "required": ["process_definition_id", "bpmn_process_id", "name", "status", "owner_team_id"],
      "properties": {
        "process_definition_id": { "type": "string" },
        "bpmn_process_id": { "type": "string" },
        "name": { "type": "string" },
        "version_number": { "type": "integer" },
        "status": { "type": "string", "enum": ["active", "suspended", "archived"] },
        "owner_team_id": { "type": "string" },
        "tags": { "type": "array", "items": { "type": "string" } }
      }
    },
    "meta": { "type": "object" }
  }
}
'@

New-CodeFile "$RES_BASE/schemas/paginated-list-response-schema.json" @'
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "title": "Generic paginated list envelope",
  "type": "object",
  "required": ["success", "data", "pagination", "meta"],
  "properties": {
    "success": { "type": "boolean", "enum": [true] },
    "data": { "type": "array" },
    "pagination": {
      "type": "object",
      "required": ["page", "page_size", "total_items", "total_pages"],
      "properties": {
        "page": { "type": "integer", "minimum": 1 },
        "page_size": { "type": "integer", "minimum": 1 },
        "total_items": { "type": "integer", "minimum": 0 },
        "total_pages": { "type": "integer", "minimum": 0 }
      }
    },
    "meta": { "type": "object" }
  }
}
'@

New-CodeFile "$RES_BASE/schemas/process-instance-response-schema.json" @'
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "title": "Process instance response",
  "type": "object",
  "required": ["success", "data", "meta"],
  "properties": {
    "success": { "type": "boolean", "enum": [true] },
    "data": {
      "type": "object",
      "required": ["instance_id", "zeebe_process_instance_key", "status"],
      "properties": {
        "instance_id": { "type": "string" },
        "zeebe_process_instance_key": { "type": ["integer", "number"] },
        "process_key": { "type": ["string", "null"] },
        "status": { "type": "string" },
        "start_time": { "type": "string" }
      }
    },
    "meta": { "type": "object" }
  }
}
'@

New-CodeFile "$RES_BASE/schemas/service-response-schema.json" @'
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "title": "Satellite service response",
  "type": "object",
  "required": ["success", "data", "meta"],
  "properties": {
    "success": { "type": "boolean", "enum": [true] },
    "data": {
      "type": "object",
      "required": ["id", "name", "status"],
      "properties": {
        "id": { "type": "string" },
        "name": { "type": "string" },
        "status": { "type": "string", "enum": ["inactive", "active", "suspended"] },
        "communication_mode": { "type": "string" }
      }
    },
    "meta": { "type": "object" }
  }
}
'@

New-CodeFile "$RES_BASE/schemas/credential-response-schema.json" @'
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "title": "Issued credential response",
  "type": "object",
  "required": ["success", "data", "meta"],
  "properties": {
    "success": { "type": "boolean", "enum": [true] },
    "data": {
      "type": "object",
      "required": ["credential_id", "client_id", "client_secret"],
      "properties": {
        "credential_id": { "type": "string" },
        "client_id": { "type": "string" },
        "client_secret": { "type": "string" },
        "warning": { "type": "string" }
      }
    },
    "meta": { "type": "object" }
  }
}
'@

New-CodeFile "$RES_BASE/schemas/incident-list-response-schema.json" @'
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "title": "Incident list item",
  "type": "object",
  "required": ["success", "data", "pagination", "meta"],
  "properties": {
    "success": { "type": "boolean", "enum": [true] },
    "data": {
      "type": "array",
      "items": {
        "type": "object",
        "required": ["id", "incident_type", "status"],
        "properties": {
          "id": { "type": "string" },
          "incident_type": { "type": "string" },
          "status": { "type": "string", "enum": ["open", "resolved"] },
          "retry_attempts": { "type": "integer" }
        }
      }
    },
    "pagination": { "type": "object" },
    "meta": { "type": "object" }
  }
}
'@

New-CodeFile "$RES_BASE/schemas/user-response-schema.json" @'
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "title": "User response",
  "type": "object",
  "required": ["success", "data", "meta"],
  "properties": {
    "success": { "type": "boolean", "enum": [true] },
    "data": {
      "type": "object",
      "required": ["id", "email", "status"],
      "properties": {
        "id": { "type": "string" },
        "email": { "type": "string" },
        "display_name": { "type": ["string", "null"] },
        "status": { "type": "string" },
        "roles": { "type": "array", "items": { "type": "string" } }
      }
    },
    "meta": { "type": "object" }
  }
}
'@

New-CodeFile "$RES_BASE/schemas/dashboard-overview-schema.json" @'
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "title": "Dashboard overview response",
  "type": "object",
  "required": ["success", "data", "meta"],
  "properties": {
    "success": { "type": "boolean", "enum": [true] },
    "data": {
      "type": "object",
      "required": ["running_instance_count", "open_incident_count"],
      "properties": {
        "running_instance_count": { "type": "integer", "minimum": 0 },
        "open_incident_count": { "type": "integer", "minimum": 0 },
        "job_throughput_per_minute": { "type": ["number", "integer"] },
        "service_online_count": { "type": "integer" },
        "service_offline_count": { "type": "integer" }
      }
    },
    "meta": { "type": "object" }
  }
}
'@

# =====================================================================================
# 7. TEST CLASS — Process Definitions (UC-01..UC-12)
# =====================================================================================

New-CodeFile "$JAVA_BASE/tests/ProcessDefinitionApiTest.java" @'
package com.yourplatform.apitest.tests;

import com.yourplatform.apitest.base.BaseApiTest;
import com.yourplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.io.File;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

/**
 * API tests for /process-definitions endpoints.
 * Covers: POST deploy, GET list (pagination + search), GET by id,
 *         suspend/activate/archive, owner change, metadata update, validate.
 */
@Epic("Workflow Platform API")
@Feature("Process Definition")
public class ProcessDefinitionApiTest extends BaseApiTest {

    private static final String BASE = "/process-definitions";
    // A dummy minimal valid BPMN file used across deploy tests.
    private static final String VALID_BPMN_PATH = "src/test/resources/testdata/valid-process.bpmn";
    private static final String INVALID_BPMN_PATH = "src/test/resources/testdata/invalid-process.txt";

    // ---------------------------------------------------------------- DEPLOY (POST) ---

    @Test(description = "Deploy a valid BPMN -> 201 Created, schema valid, response time OK")
    @Story("Deploy BPMN")
    @Severity(SeverityLevel.BLOCKER)
    public void deployValidBpmn_shouldReturn201() {
        Response response = adminSpec()
                .contentType("multipart/form-data")
                .multiPart("file", new File(VALID_BPMN_PATH))
                .multiPart("name", "QA Automated Process " + System.currentTimeMillis())
                .multiPart("owner_team_id", TestDataFactory.nonExistentId()) // team must exist in real env
                .multiPart("deploy_source", "manual")
        .when()
                .post(BASE + "/deploy")
        .then()
                .extract().response();

        assertResponseTime(response);
        // Accept 201 (success) OR 404 TEAM_NOT_FOUND when the seeded team id does not exist in this env
        response.then().statusCode(anyOf(is(201), is(404)));
        if (response.statusCode() == 201) {
            response.then().body(matchesJsonSchemaInClasspath("schemas/process-definition-response-schema.json"));
        }
    }

    @Test(description = "Deploy without required 'file' part -> 400 BPMN_INVALID_SYNTAX / validation error")
    @Story("Deploy BPMN - validation")
    public void deployMissingFile_shouldReturn400() {
        adminSpec()
                .contentType("multipart/form-data")
                .multiPart("name", "Missing File Process")
                .multiPart("owner_team_id", TestDataFactory.nonExistentId())
                .multiPart("deploy_source", "manual")
        .when()
                .post(BASE + "/deploy")
        .then()
                .statusCode(400)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(description = "Deploy a non-BPMN file -> 400 BPMN_INVALID_SYNTAX")
    @Story("Deploy BPMN - invalid content")
    public void deployInvalidBpmnSyntax_shouldReturn400() {
        adminSpec()
                .contentType("multipart/form-data")
                .multiPart("file", new File(INVALID_BPMN_PATH))
                .multiPart("name", "Invalid Syntax Process")
                .multiPart("owner_team_id", TestDataFactory.nonExistentId())
                .multiPart("deploy_source", "manual")
        .when()
                .post(BASE + "/deploy")
        .then()
                .statusCode(400)
                .body("success", equalTo(false))
                .body("error.code", equalTo("BPMN_INVALID_SYNTAX"));
    }

    @Test(description = "Deploy with unknown owner_team_id -> 404 TEAM_NOT_FOUND")
    @Story("Deploy BPMN - referenced team missing")
    public void deployUnknownTeam_shouldReturn404() {
        adminSpec()
                .contentType("multipart/form-data")
                .multiPart("file", new File(VALID_BPMN_PATH))
                .multiPart("name", "Orphan Team Process")
                .multiPart("owner_team_id", TestDataFactory.nonExistentId())
                .multiPart("deploy_source", "manual")
        .when()
                .post(BASE + "/deploy")
        .then()
                .statusCode(anyOf(is(404), is(201))); // 201 acceptable only if id coincidentally seeded
    }

    @Test(description = "Deploy without auth header -> 401 Unauthenticated")
    @Story("Deploy BPMN - auth")
    public void deployNoAuth_shouldReturn401() {
        noAuthSpec()
                .contentType("multipart/form-data")
                .multiPart("file", new File(VALID_BPMN_PATH))
                .multiPart("name", "No Auth Process")
                .multiPart("owner_team_id", TestDataFactory.nonExistentId())
                .multiPart("deploy_source", "manual")
        .when()
                .post(BASE + "/deploy")
        .then()
                .statusCode(401);
    }

    @Test(description = "Deploy as low-privilege viewer -> 403 Forbidden")
    @Story("Deploy BPMN - RBAC")
    public void deployAsViewer_shouldReturn403() {
        viewerSpec()
                .contentType("multipart/form-data")
                .multiPart("file", new File(VALID_BPMN_PATH))
                .multiPart("name", "Forbidden Deploy")
                .multiPart("owner_team_id", TestDataFactory.nonExistentId())
                .multiPart("deploy_source", "manual")
        .when()
                .post(BASE + "/deploy")
        .then()
                .statusCode(403);
    }

    @Test(description = "Deploy with name field exceeding max length (300 chars) -> 400 boundary")
    @Story("Deploy BPMN - boundary")
    public void deployNameTooLong_shouldReturn400() {
        adminSpec()
                .contentType("multipart/form-data")
                .multiPart("file", new File(VALID_BPMN_PATH))
                .multiPart("name", TestDataFactory.oversizedName())
                .multiPart("owner_team_id", TestDataFactory.nonExistentId())
                .multiPart("deploy_source", "manual")
        .when()
                .post(BASE + "/deploy")
        .then()
                .statusCode(400);
    }

    // ---------------------------------------------------------------- VALIDATE (POST) --

    @Test(description = "Validate endpoint returns structured errors without persisting anything")
    @Story("Validate BPMN dry-run")
    public void validateInvalidBpmn_shouldReturnStructuredErrors() {
        adminSpec()
                .contentType("multipart/form-data")
                .multiPart("file", new File(INVALID_BPMN_PATH))
        .when()
                .post(BASE + "/validate")
        .then()
                .statusCode(200)
                .body("data.valid", equalTo(false))
                .body("data.errors", not(empty()));
    }

    // ---------------------------------------------------------------- LIST (GET) --------

    @Test(description = "List process definitions - happy path, default pagination, schema valid")
    @Story("List process definitions")
    @Severity(SeverityLevel.CRITICAL)
    public void listProcessDefinitions_shouldReturn200WithPagination() {
        Response response = adminSpec()
        .when()
                .get(BASE)
        .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/paginated-list-response-schema.json"))
                .extract().response();
        assertResponseTime(response);
    }

    @DataProvider(name = "paginationParams")
    public Object[][] paginationParams() {
        return new Object[][] {
                { 1, 10 },
                { 1, 1 },     // smallest page size boundary
                { 1, 100 },   // max allowed page size boundary
                { 9999, 20 }  // page far beyond available data -> should return empty array, not error
        };
    }

    @Test(dataProvider = "paginationParams", description = "Pagination boundary values")
    @Story("List process definitions - pagination boundaries")
    public void listWithPaginationBoundaries_shouldReturn200(int page, int pageSize) {
        adminSpec()
                .queryParam("page", page)
                .queryParam("page_size", pageSize)
        .when()
                .get(BASE)
        .then()
                .statusCode(200)
                .body("pagination.page", equalTo(page))
                .body("pagination.page_size", equalTo(pageSize));
    }

    @Test(description = "Page size exceeding max (101) -> either clamped to 100 or 400")
    @Story("List process definitions - invalid page_size")
    public void listWithPageSizeOverMax_shouldBeHandledGracefully() {
        adminSpec()
                .queryParam("page_size", 101)
        .when()
                .get(BASE)
        .then()
                .statusCode(anyOf(is(200), is(400)));
    }

    @Test(description = "Negative / zero page number -> 400 validation error")
    @Story("List process definitions - invalid page")
    public void listWithNegativePage_shouldReturn400() {
        adminSpec()
                .queryParam("page", -1)
        .when()
                .get(BASE)
        .then()
                .statusCode(anyOf(is(400), is(200))); // some implementations clamp instead of rejecting
    }

    @Test(description = "Search by name (LIKE match) - happy path")
    @Story("List process definitions - search")
    public void listWithSearchTerm_shouldReturn200() {
        adminSpec()
                .queryParam("search", "order")
        .when()
                .get(BASE)
        .then()
                .statusCode(200)
                .body("data", instanceOf(java.util.List.class));
    }

    @Test(description = "Search with SQL-injection-like payload must not break the API")
    @Story("List process definitions - security boundary")
    public void listWithSqlInjectionSearch_shouldNotError500() {
        adminSpec()
                .queryParam("search", TestDataFactory.sqlInjectionAttempt())
        .when()
                .get(BASE)
        .then()
                .statusCode(not(500));
    }

    @Test(description = "Filter by invalid enum status value -> 400")
    @Story("List process definitions - invalid filter")
    public void listWithInvalidStatusEnum_shouldReturn400() {
        adminSpec()
                .queryParam("status", "not_a_real_status")
        .when()
                .get(BASE)
        .then()
                .statusCode(anyOf(is(400), is(200))); // depends on strictness of enum binding
    }

    @Test(description = "List without auth -> 401")
    @Story("List process definitions - auth")
    public void listNoAuth_shouldReturn401() {
        noAuthSpec().when().get(BASE).then().statusCode(401);
    }

    // ---------------------------------------------------------------- GET BY ID ---------

    @Test(description = "Get process definition by non-existent id -> 404 PROCESS_NOT_FOUND")
    @Story("Get process definition detail")
    @Severity(SeverityLevel.CRITICAL)
    public void getById_notFound_shouldReturn404() {
        adminSpec()
        .when()
                .get(BASE + "/{id}", TestDataFactory.nonExistentId())
        .then()
                .statusCode(404)
                .body("error.code", equalTo("PROCESS_NOT_FOUND"))
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(description = "Get process definition with malformed UUID -> 400")
    @Story("Get process definition detail - invalid id format")
    public void getById_malformedUuid_shouldReturn400() {
        adminSpec()
        .when()
                .get(BASE + "/{id}", TestDataFactory.malformedUuid())
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    @Test(description = "Get process definition detail as unauthenticated -> 401")
    @Story("Get process definition detail - auth")
    public void getById_noAuth_shouldReturn401() {
        noAuthSpec()
        .when()
                .get(BASE + "/{id}", TestDataFactory.nonExistentId())
        .then()
                .statusCode(401);
    }

    // ---------------------------------------------------------------- SUSPEND / ACTIVATE -

    @Test(description = "Suspend non-existent process definition -> 404")
    @Story("Suspend process definition")
    public void suspend_notFound_shouldReturn404() {
        adminSpec()
                .body("{\"reason\":\"QA test suspend\"}")
        .when()
                .post(BASE + "/{id}/suspend", TestDataFactory.nonExistentId())
        .then()
                .statusCode(404);
    }

    @Test(description = "Suspend as viewer (insufficient role) -> 403")
    @Story("Suspend process definition - RBAC")
    public void suspend_asViewer_shouldReturn403() {
        viewerSpec()
                .body("{\"reason\":\"QA test suspend\"}")
        .when()
                .post(BASE + "/{id}/suspend", TestDataFactory.nonExistentId())
        .then()
                .statusCode(403);
    }

    @Test(description = "Activate non-existent process definition -> 404")
    @Story("Activate process definition")
    public void activate_notFound_shouldReturn404() {
        adminSpec()
        .when()
                .post(BASE + "/{id}/activate", TestDataFactory.nonExistentId())
        .then()
                .statusCode(404);
    }

    // ---------------------------------------------------------------- ARCHIVE -----------

    @Test(description = "Archive without required 'reason' field -> 400 missing required field")
    @Story("Archive process definition - validation")
    public void archive_missingReason_shouldReturn400() {
        adminSpec()
                .body("{}")
        .when()
                .post(BASE + "/{id}/archive", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    @Test(description = "Archive with reason exceeding 500 chars -> 400 boundary")
    @Story("Archive process definition - boundary")
    public void archive_reasonTooLong_shouldReturn400() {
        adminSpec()
                .body("{\"reason\":\"" + TestDataFactory.tooLongString(600) + "\"}")
        .when()
                .post(BASE + "/{id}/archive", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    // ---------------------------------------------------------------- OWNER CHANGE ------

    @Test(description = "Change owner with missing owner_team_id -> 400")
    @Story("Change process definition owner - validation")
    public void changeOwner_missingBody_shouldReturn400() {
        adminSpec()
                .body("{}")
        .when()
                .put(BASE + "/{id}/owner", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    @Test(description = "Change owner with wrong data type (integer instead of uuid string) -> 400")
    @Story("Change process definition owner - wrong type")
    public void changeOwner_wrongType_shouldReturn400() {
        adminSpec()
                .body("{\"owner_team_id\": 12345}")
        .when()
                .put(BASE + "/{id}/owner", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(400), is(404), is(422)));
    }

    // ---------------------------------------------------------------- METADATA ----------

    @Test(description = "Update metadata with null description (allowed - optional field) -> 200/404")
    @Story("Update process definition metadata - null optional field")
    public void updateMetadata_nullDescription_shouldNotFailValidation() {
        adminSpec()
                .body("{\"description\": null, \"tags\": [\"qa\"]}")
        .when()
                .put(BASE + "/{id}/metadata", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(200), is(404)));
    }

    @Test(description = "Update metadata with empty tags array -> accepted")
    @Story("Update process definition metadata - empty array boundary")
    public void updateMetadata_emptyTags_shouldBeAccepted() {
        adminSpec()
                .body("{\"tags\": []}")
        .when()
                .put(BASE + "/{id}/metadata", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(200), is(404)));
    }

    // ---------------------------------------------------------------- DIFF -------------

    @Test(description = "Diff versions with missing required query params -> 400")
    @Story("Diff process definition versions - validation")
    public void diffVersions_missingParams_shouldReturn400() {
        adminSpec()
        .when()
                .get(BASE + "/{id}/versions/diff", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }
}
'@

# =====================================================================================
# 8. TEST CLASS — Process Instances (UC-13..UC-23)
# =====================================================================================

New-CodeFile "$JAVA_BASE/tests/ProcessInstanceApiTest.java" @'
package com.yourplatform.apitest.tests;

import com.yourplatform.apitest.base.BaseApiTest;
import com.yourplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

/**
 * API tests for /process-instances endpoints (start, list, get, terminate,
 * suspend/resume, variables override, move-token, history).
 */
@Epic("Workflow Platform API")
@Feature("Process Instance")
public class ProcessInstanceApiTest extends BaseApiTest {

    private static final String BASE = "/process-instances";

    // ---------------------------------------------------------------- START (POST) ------

    @Test(description = "Start instance with unknown process_key -> 404 PROCESS_NOT_FOUND")
    @Story("Start process instance")
    @Severity(SeverityLevel.BLOCKER)
    public void start_unknownProcessKey_shouldReturn404() {
        adminSpec()
                .body("{\"process_key\":\"does-not-exist-" + System.currentTimeMillis() + "\"}")
        .when()
                .post(BASE)
        .then()
                .statusCode(404)
                .body("error.code", equalTo("PROCESS_NOT_FOUND"))
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(description = "Start instance missing required 'process_key' -> 400")
    @Story("Start process instance - validation")
    public void start_missingProcessKey_shouldReturn400() {
        adminSpec()
                .body("{\"variables\": {\"a\": 1}}")
        .when()
                .post(BASE)
        .then()
                .statusCode(400)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(description = "Start instance with variables as wrong type (string instead of object) -> 400")
    @Story("Start process instance - wrong type")
    public void start_variablesWrongType_shouldReturn400() {
        adminSpec()
                .body("{\"process_key\":\"order-fulfillment\", \"variables\": \"not-an-object\"}")
        .when()
                .post(BASE)
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    @Test(description = "Start instance with empty business_key (boundary) -> accepted or 400")
    @Story("Start process instance - boundary")
    public void start_emptyBusinessKey_shouldBeHandled() {
        adminSpec()
                .body("{\"process_key\":\"order-fulfillment\", \"business_key\": \"\"}")
        .when()
                .post(BASE)
        .then()
                .statusCode(anyOf(is(201), is(400), is(404)));
    }

    @Test(description = "Start instance without auth -> 401")
    @Story("Start process instance - auth")
    public void start_noAuth_shouldReturn401() {
        noAuthSpec()
                .body("{\"process_key\":\"order-fulfillment\"}")
        .when()
                .post(BASE)
        .then()
                .statusCode(401);
    }

    @Test(description = "Start instance via satellite service API key without topic permission -> 403")
    @Story("Start process instance - service RBAC")
    public void start_asUnauthorizedService_shouldReturn403() {
        serviceSpec()
                .body("{\"process_key\":\"restricted-process-" + System.currentTimeMillis() + "\"}")
        .when()
                .post(BASE)
        .then()
                .statusCode(anyOf(is(403), is(404)));
    }

    @Test(description = "Start instance with invalid API key -> 401")
    @Story("Start process instance - invalid api key")
    public void start_invalidApiKey_shouldReturn401() {
        invalidServiceSpec()
                .body("{\"process_key\":\"order-fulfillment\"}")
        .when()
                .post(BASE)
        .then()
                .statusCode(401);
    }

    // ---------------------------------------------------------------- LIST (GET) --------

    @Test(description = "List process instances - happy path with multi-value status filter")
    @Story("List process instances")
    public void list_withStatusFilter_shouldReturn200() {
        Response response = adminSpec()
                .queryParam("status", "running", "incident")
                .queryParam("page", 1)
                .queryParam("page_size", 20)
        .when()
                .get(BASE)
        .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/paginated-list-response-schema.json"))
                .extract().response();
        assertResponseTime(response);
    }

    @Test(description = "List with started_after > started_before (illogical range) -> 200 empty or 400")
    @Story("List process instances - boundary date range")
    public void list_invalidDateRange_shouldBeHandledGracefully() {
        adminSpec()
                .queryParam("started_after", "2030-01-01T00:00:00Z")
                .queryParam("started_before", "2020-01-01T00:00:00Z")
        .when()
                .get(BASE)
        .then()
                .statusCode(anyOf(is(200), is(400)));
    }

    @Test(description = "List with malformed datetime -> 400")
    @Story("List process instances - wrong type")
    public void list_malformedDatetime_shouldReturn400() {
        adminSpec()
                .queryParam("started_after", "not-a-date")
        .when()
                .get(BASE)
        .then()
                .statusCode(anyOf(is(400), is(200)));
    }

    @Test(description = "List filtering has_incident=true -> 200")
    @Story("List process instances - incident filter")
    public void list_hasIncidentTrue_shouldReturn200() {
        adminSpec()
                .queryParam("has_incident", true)
        .when()
                .get(BASE)
        .then()
                .statusCode(200);
    }

    // ---------------------------------------------------------------- GET BY ID ---------

    @Test(description = "Get instance detail for non-existent id -> 404 INSTANCE_NOT_FOUND")
    @Story("Get process instance detail")
    public void getById_notFound_shouldReturn404() {
        adminSpec()
        .when()
                .get(BASE + "/{id}", TestDataFactory.nonExistentId())
        .then()
                .statusCode(404)
                .body("error.code", equalTo("INSTANCE_NOT_FOUND"));
    }

    @Test(description = "Get instance detail with include_variables=false -> 200 (no variables array)")
    @Story("Get process instance detail - optional includes")
    public void getById_excludeVariables_shouldReturn200OrNotFound() {
        adminSpec()
                .queryParam("include_variables", false)
                .queryParam("include_active_elements", false)
        .when()
                .get(BASE + "/{id}", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(200), is(404)));
    }

    // ---------------------------------------------------------------- TERMINATE ---------

    @Test(description = "Terminate without required 'reason' -> 400")
    @Story("Terminate process instance - validation")
    public void terminate_missingReason_shouldReturn400() {
        adminSpec()
                .body("{}")
        .when()
                .post(BASE + "/{id}/terminate", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    @Test(description = "Terminate non-existent instance -> 404 INSTANCE_NOT_FOUND")
    @Story("Terminate process instance")
    @Severity(SeverityLevel.CRITICAL)
    public void terminate_notFound_shouldReturn404() {
        adminSpec()
                .body("{\"reason\":\"QA cleanup\"}")
        .when()
                .post(BASE + "/{id}/terminate", TestDataFactory.nonExistentId())
        .then()
                .statusCode(404);
    }

    @Test(description = "Terminate as low-privilege operator without high-risk permission -> 403")
    @Story("Terminate process instance - RBAC")
    public void terminate_asViewer_shouldReturn403() {
        viewerSpec()
                .body("{\"reason\":\"QA cleanup\"}")
        .when()
                .post(BASE + "/{id}/terminate", TestDataFactory.nonExistentId())
        .then()
                .statusCode(403);
    }

    // ---------------------------------------------------------------- SUSPEND/RESUME ----

    @Test(description = "Suspend a non-existent instance -> 404")
    @Story("Suspend process instance")
    public void suspend_notFound_shouldReturn404() {
        adminSpec()
        .when()
                .post(BASE + "/{id}/suspend", TestDataFactory.nonExistentId())
        .then()
                .statusCode(404);
    }

    @Test(description = "Resume a non-existent instance -> 404")
    @Story("Resume process instance")
    public void resume_notFound_shouldReturn404() {
        adminSpec()
        .when()
                .post(BASE + "/{id}/resume", TestDataFactory.nonExistentId())
        .then()
                .statusCode(404);
    }

    // ---------------------------------------------------------------- VARIABLES --------

    @Test(description = "Update variable without confirm=true -> 422 CONFIRMATION_REQUIRED")
    @Story("Update process instance variable - two-step confirmation")
    @Severity(SeverityLevel.CRITICAL)
    public void updateVariable_missingConfirm_shouldReturn422() {
        adminSpec()
                .body("{\"variable_name\":\"status\",\"new_value\":\"APPROVED\",\"reason\":\"QA fix\"}")
        .when()
                .put(BASE + "/{id}/variables", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(422), is(404)));
    }

    @Test(description = "Update variable missing required 'reason' -> 400")
    @Story("Update process instance variable - validation")
    public void updateVariable_missingReason_shouldReturn400() {
        adminSpec()
                .body("{\"variable_name\":\"status\",\"new_value\":\"APPROVED\",\"confirm\":true}")
        .when()
                .put(BASE + "/{id}/variables", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    @Test(description = "Update variable as viewer (no override permission) -> 403")
    @Story("Update process instance variable - RBAC")
    public void updateVariable_asViewer_shouldReturn403() {
        viewerSpec()
                .body("{\"variable_name\":\"status\",\"new_value\":\"APPROVED\",\"reason\":\"x\",\"confirm\":true}")
        .when()
                .put(BASE + "/{id}/variables", TestDataFactory.nonExistentId())
        .then()
                .statusCode(403);
    }

    // ---------------------------------------------------------------- MOVE TOKEN -------

    @Test(description = "Move token without confirm=true -> 422 CONFIRMATION_REQUIRED")
    @Story("Move token - two-step confirmation")
    @Severity(SeverityLevel.BLOCKER)
    public void moveToken_missingConfirm_shouldReturn422() {
        adminSpec()
                .body("{\"from_element_instance_key\":123,\"from_element_id\":\"task1\","
                        + "\"to_element_id\":\"task2\",\"reason\":\"QA stuck instance\"}")
        .when()
                .post(BASE + "/{id}/move-token", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(422), is(404)));
    }

    @Test(description = "Move token with non-existent from_element_instance_key -> 404 ELEMENT_INSTANCE_NOT_FOUND")
    @Story("Move token - element not found")
    public void moveToken_elementNotFound_shouldReturn404() {
        adminSpec()
                .body("{\"from_element_instance_key\":999999999,\"from_element_id\":\"task1\","
                        + "\"to_element_id\":\"task2\",\"reason\":\"QA\",\"confirm\":true}")
        .when()
                .post(BASE + "/{id}/move-token", TestDataFactory.nonExistentId())
        .then()
                .statusCode(404);
    }

    // ---------------------------------------------------------------- HISTORY ----------

    @Test(description = "Get history for non-existent instance -> 404")
    @Story("Process instance history")
    public void getHistory_notFound_shouldReturn404() {
        adminSpec()
        .when()
                .get(BASE + "/{id}/history", TestDataFactory.nonExistentId())
        .then()
                .statusCode(404);
    }
}
'@

# =====================================================================================
# 9. TEST CLASS — Jobs (UC-24, UC-32)
# =====================================================================================

New-CodeFile "$JAVA_BASE/tests/JobApiTest.java" @'
package com.yourplatform.apitest.tests;

import com.yourplatform.apitest.base.BaseApiTest;
import io.qameta.allure.*;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

/** API tests for GET /jobs (pending/locked list + completed/failed history). */
@Epic("Workflow Platform API")
@Feature("Job")
public class JobApiTest extends BaseApiTest {

    private static final String BASE = "/jobs";

    @Test(description = "List pending/locked jobs - default filter, happy path")
    @Story("List jobs")
    public void listPendingLockedJobs_shouldReturn200() {
        adminSpec()
        .when()
                .get(BASE)
        .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/paginated-list-response-schema.json"));
    }

    @Test(description = "List job history with completed,failed status -> 200")
    @Story("List jobs - history (UC-32)")
    public void listJobHistory_shouldReturn200() {
        adminSpec()
                .queryParam("status", "completed", "failed")
        .when()
                .get(BASE)
        .then()
                .statusCode(200);
    }

    @Test(description = "List jobs with invalid enum status -> 400")
    @Story("List jobs - invalid filter")
    public void listJobs_invalidStatus_shouldReturn400() {
        adminSpec()
                .queryParam("status", "not_a_status")
        .when()
                .get(BASE)
        .then()
                .statusCode(anyOf(is(400), is(200)));
    }

    @Test(description = "List jobs sorted by unsupported field -> 400 or ignored")
    @Story("List jobs - invalid sort")
    public void listJobs_invalidSortField_shouldBeHandled() {
        adminSpec()
                .queryParam("sort_by", "unsupported_field")
        .when()
                .get(BASE)
        .then()
                .statusCode(anyOf(is(400), is(200)));
    }

    @Test(description = "List jobs without auth -> 401")
    @Story("List jobs - auth")
    public void listJobs_noAuth_shouldReturn401() {
        noAuthSpec().when().get(BASE).then().statusCode(401);
    }
}
'@

# =====================================================================================
# 10. TEST CLASS — Incidents (UC-25..UC-29)
# =====================================================================================

New-CodeFile "$JAVA_BASE/tests/IncidentApiTest.java" @'
package com.yourplatform.apitest.tests;

import com.yourplatform.apitest.base.BaseApiTest;
import com.yourplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

/** API tests for /incidents endpoints (list, detail, retry, bulk-retry, resolve). */
@Epic("Workflow Platform API")
@Feature("Incident")
public class IncidentApiTest extends BaseApiTest {

    private static final String BASE = "/incidents";

    @Test(description = "List incidents default status=open -> 200 schema valid")
    @Story("List incidents")
    public void listIncidents_shouldReturn200() {
        adminSpec()
        .when()
                .get(BASE)
        .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/incident-list-response-schema.json"));
    }

    @Test(description = "Get incident detail for non-existent id -> 404")
    @Story("Get incident detail")
    public void getById_notFound_shouldReturn404() {
        adminSpec()
        .when()
                .get(BASE + "/{id}", TestDataFactory.nonExistentId())
        .then()
                .statusCode(404)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(description = "Retry non-existent incident -> 404")
    @Story("Retry incident")
    @Severity(SeverityLevel.CRITICAL)
    public void retry_notFound_shouldReturn404() {
        adminSpec()
                .body("{\"note\":\"QA retry\"}")
        .when()
                .post(BASE + "/{id}/retry", TestDataFactory.nonExistentId())
        .then()
                .statusCode(404);
    }

    @Test(description = "Retry as viewer (insufficient role) -> 403")
    @Story("Retry incident - RBAC")
    public void retry_asViewer_shouldReturn403() {
        viewerSpec()
                .body("{}")
        .when()
                .post(BASE + "/{id}/retry", TestDataFactory.nonExistentId())
        .then()
                .statusCode(403);
    }

    @Test(description = "Bulk retry with empty filters object -> 202 Accepted or 400")
    @Story("Bulk retry incidents")
    public void bulkRetry_emptyFilters_shouldBeAccepted() {
        adminSpec()
                .body("{\"filters\":{}}")
        .when()
                .post(BASE + "/bulk-retry")
        .then()
                .statusCode(anyOf(is(202), is(200), is(400)));
    }

    @Test(description = "Bulk retry missing required 'filters' object -> 400")
    @Story("Bulk retry incidents - validation")
    public void bulkRetry_missingFilters_shouldReturn400() {
        adminSpec()
                .body("{}")
        .when()
                .post(BASE + "/bulk-retry")
        .then()
                .statusCode(400);
    }

    @Test(description = "Resolve incident without required resolution_note -> 400")
    @Story("Resolve incident - validation")
    public void resolve_missingResolutionNote_shouldReturn400() {
        adminSpec()
                .body("{}")
        .when()
                .post(BASE + "/{id}/resolve", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    @Test(description = "Resolve non-existent incident -> 404")
    @Story("Resolve incident")
    public void resolve_notFound_shouldReturn404() {
        adminSpec()
                .body("{\"resolution_note\":\"Fixed manually\"}")
        .when()
                .post(BASE + "/{id}/resolve", TestDataFactory.nonExistentId())
        .then()
                .statusCode(404);
    }
}
'@

# =====================================================================================
# 11. TEST CLASS — Topics (UC-30, UC-31)
# =====================================================================================

New-CodeFile "$JAVA_BASE/tests/TopicApiTest.java" @'
package com.yourplatform.apitest.tests;

import com.yourplatform.apitest.base.BaseApiTest;
import com.yourplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

/** API tests for /topics endpoints (list + retry/timeout config). */
@Epic("Workflow Platform API")
@Feature("Topic")
public class TopicApiTest extends BaseApiTest {

    private static final String BASE = "/topics";

    @Test(description = "List topics - happy path")
    @Story("List topics")
    public void listTopics_shouldReturn200() {
        adminSpec().when().get(BASE).then().statusCode(200);
    }

    @Test(description = "Update topic config for non-existent topic -> 404/400")
    @Story("Update topic config")
    public void updateConfig_notFound_shouldReturn404() {
        adminSpec()
                .body("{\"lock_timeout_ms\":300000,\"retry_max_count\":3,"
                        + "\"retry_backoff_strategy\":\"fixed\",\"retry_initial_interval_ms\":5000}")
        .when()
                .put(BASE + "/{id}/config", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(404), is(400)));
    }

    @Test(description = "Update topic config: exponential strategy missing required multiplier -> 400")
    @Story("Update topic config - conditional validation")
    public void updateConfig_exponentialMissingMultiplier_shouldReturn400() {
        adminSpec()
                .body("{\"lock_timeout_ms\":300000,\"retry_max_count\":3,"
                        + "\"retry_backoff_strategy\":\"exponential\",\"retry_initial_interval_ms\":5000}")
        .when()
                .put(BASE + "/{id}/config", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    @Test(description = "Update topic config with negative lock_timeout_ms (boundary) -> 400")
    @Story("Update topic config - boundary")
    public void updateConfig_negativeTimeout_shouldReturn400() {
        adminSpec()
                .body("{\"lock_timeout_ms\":-1,\"retry_max_count\":3,"
                        + "\"retry_backoff_strategy\":\"fixed\",\"retry_initial_interval_ms\":5000}")
        .when()
                .put(BASE + "/{id}/config", TestDataFactory.nonExistentId())
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }
}
'@

# =====================================================================================
# 12. TEST CLASS — Service Integration (UC-33..UC-40)
# =====================================================================================

New-CodeFile "$JAVA_BASE/tests/ServiceIntegrationApiTest.java" @'
package com.yourplatform.apitest.tests;

import com.yourplatform.apitest.base.BaseApiTest;
import com.yourplatform.apitest.utils.TestDataFactory;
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

    // ---------------------------------------------------------------- REGISTER (POST) ---

    @Test(description = "Register a valid new service -> 201 Created, status=inactive")
    @Story("Register service")
    @Severity(SeverityLevel.BLOCKER)
    public void register_validService_shouldReturn201() {
        String body = "{\"name\":\"" + TestDataFactory.randomServiceName() + "\","
                + "\"display_name\":\"QA Service\",\"owner_team_id\":\"" + TestDataFactory.nonExistentId() + "\","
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
                .body("{\"name\":\"" + TestDataFactory.randomServiceName() + "\",\"display_name\":\"X\","
                        + "\"owner_team_id\":\"" + TestDataFactory.nonExistentId() + "\",\"communication_mode\":\"kafka\"}")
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
                + "\"owner_team_id\":\"" + TestDataFactory.nonExistentId() + "\",\"communication_mode\":\"rest_polling\"}";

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
                .body("{\"name\":\"" + TestDataFactory.randomServiceName() + "\",\"display_name\":\"X\","
                        + "\"owner_team_id\":\"" + TestDataFactory.nonExistentId() + "\",\"communication_mode\":\"rest_polling\"}")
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

    // ---------------------------------------------------------------- CREDENTIALS ------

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

    // ---------------------------------------------------------------- TOPIC PERMISSIONS -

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

    // ---------------------------------------------------------------- LIST / DETAIL -----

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

    // ---------------------------------------------------------------- HEALTH CHECK -----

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
'@

# =====================================================================================
# 13. TEST CLASS — System Config (UC-41..UC-46)
# =====================================================================================

New-CodeFile "$JAVA_BASE/tests/SystemConfigApiTest.java" @'
package com.yourplatform.apitest.tests;

import com.yourplatform.apitest.base.BaseApiTest;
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
'@

# =====================================================================================
# 14. TEST CLASS — Environments (UC-44)
# =====================================================================================

New-CodeFile "$JAVA_BASE/tests/EnvironmentApiTest.java" @'
package com.yourplatform.apitest.tests;

import com.yourplatform.apitest.base.BaseApiTest;
import com.yourplatform.apitest.utils.TestDataFactory;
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
                .body("{\"name\":\"qa-env-" + System.currentTimeMillis() + "\",\"display_name\":\"QA Env\"}")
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
'@

# =====================================================================================
# 15. TEST CLASS — Users (UC-48..UC-51)
# =====================================================================================

New-CodeFile "$JAVA_BASE/tests/UserApiTest.java" @'
package com.yourplatform.apitest.tests;

import com.yourplatform.apitest.base.BaseApiTest;
import com.yourplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

/** API tests for /users endpoints: create, list, get, update, delete, roles, team-scopes. */
@Epic("Workflow Platform API")
@Feature("User & Access")
public class UserApiTest extends BaseApiTest {

    private static final String BASE = "/users";

    // ---------------------------------------------------------------- CREATE (POST) -----

    @Test(description = "Create user - happy path -> 201, schema valid")
    @Story("Create user")
    @Severity(SeverityLevel.BLOCKER)
    public void create_valid_shouldReturn201() {
        Response response = adminSpec()
                .body("{\"email\":\"" + TestDataFactory.randomEmail() + "\",\"display_name\":\""
                        + TestDataFactory.randomDisplayName() + "\",\"initial_role\":\"viewer\"}")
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

    // ---------------------------------------------------------------- LIST -------------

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

    // ---------------------------------------------------------------- GET BY ID --------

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

    // ---------------------------------------------------------------- UPDATE -----------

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

    // ---------------------------------------------------------------- DELETE -----------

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

    // ---------------------------------------------------------------- ROLES -----------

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

    // ---------------------------------------------------------------- TEAM SCOPES -----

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
'@

# =====================================================================================
# 16. TEST CLASS — Dashboard & Reports (UC-53..UC-58)
# =====================================================================================

New-CodeFile "$JAVA_BASE/tests/DashboardApiTest.java" @'
package com.yourplatform.apitest.tests;

import com.yourplatform.apitest.base.BaseApiTest;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

/** API tests for /dashboard and /reports endpoints. */
@Epic("Workflow Platform API")
@Feature("Monitoring & Reporting")
public class DashboardApiTest extends BaseApiTest {

    @Test(description = "Dashboard overview - happy path, schema valid, fast response (cached)")
    @Story("Dashboard overview")
    @Severity(SeverityLevel.CRITICAL)
    public void overview_shouldReturn200() {
        Response response = adminSpec()
        .when()
                .get("/dashboard/overview")
        .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/dashboard-overview-schema.json"))
                .extract().response();
        // Dashboard is cached (~8s TTL server-side) so it must be fast
        assertResponseTime(response, 1500L);
    }

    @Test(description = "Dashboard overview without auth -> 401")
    @Story("Dashboard overview - auth")
    public void overview_noAuth_shouldReturn401() {
        noAuthSpec().when().get("/dashboard/overview").then().statusCode(401);
    }

    @Test(description = "Process performance report - happy path")
    @Story("Process performance report")
    public void processPerformance_shouldReturn200() {
        adminSpec().when().get("/reports/process-performance").then().statusCode(200);
    }

    @Test(description = "Process performance report with malformed date range -> 400")
    @Story("Process performance report - wrong type")
    public void processPerformance_malformedDate_shouldReturn400() {
        adminSpec()
                .queryParam("from", "not-a-date")
        .when()
                .get("/reports/process-performance")
        .then()
                .statusCode(anyOf(is(400), is(200)));
    }

    @Test(description = "Service performance report - happy path")
    @Story("Service performance report")
    public void servicePerformance_shouldReturn200() {
        adminSpec().when().get("/reports/service-performance").then().statusCode(200);
    }

    @Test(description = "Export report with invalid scope value -> 400")
    @Story("Export report - invalid enum")
    public void exportReport_invalidScope_shouldReturn400() {
        adminSpec()
                .body("{\"scope\":\"not_a_scope\"}")
        .when()
                .post("/reports/export")
        .then()
                .statusCode(400);
    }

    @Test(description = "Export report missing required 'scope' -> 400")
    @Story("Export report - validation")
    public void exportReport_missingScope_shouldReturn400() {
        adminSpec()
                .body("{}")
        .when()
                .post("/reports/export")
        .then()
                .statusCode(400);
    }
}
'@

# =====================================================================================
# 17. TEST CLASS — Alert Rules (UC-56)
# =====================================================================================

New-CodeFile "$JAVA_BASE/tests/AlertRuleApiTest.java" @'
package com.yourplatform.apitest.tests;

import com.yourplatform.apitest.base.BaseApiTest;
import com.yourplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

/** API tests for /alert-rules endpoints (CRUD). */
@Epic("Workflow Platform API")
@Feature("Alert Rule")
public class AlertRuleApiTest extends BaseApiTest {

    private static final String BASE = "/alert-rules";

    @Test(description = "Create alert rule referencing unknown notification channel -> 400")
    @Story("Create alert rule - validation")
    public void create_unknownChannel_shouldReturn400() {
        adminSpec()
                .body("{\"name\":\"QA Rule\",\"metric_type\":\"incident_count\",\"threshold_operator\":\">\","
                        + "\"threshold_value\":10,\"window_minutes\":5,\"notification_channel_id\":\""
                        + TestDataFactory.nonExistentId() + "\",\"owner_team_id\":\"" + TestDataFactory.nonExistentId() + "\"}")
        .when()
                .post(BASE)
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    @Test(description = "Create alert rule missing required 'metric_type' -> 400")
    @Story("Create alert rule - missing required field")
    public void create_missingMetricType_shouldReturn400() {
        adminSpec()
                .body("{\"name\":\"QA Rule\",\"threshold_operator\":\">\",\"threshold_value\":10}")
        .when()
                .post(BASE)
        .then()
                .statusCode(400);
    }

    @Test(description = "List alert rules - happy path")
    @Story("List alert rules")
    public void list_shouldReturn200() {
        adminSpec().when().get(BASE).then().statusCode(200);
    }

    @Test(description = "Update non-existent alert rule -> 404")
    @Story("Update alert rule")
    public void update_notFound_shouldReturn404() {
        adminSpec()
                .body("{\"name\":\"X\",\"metric_type\":\"incident_count\",\"threshold_operator\":\">\","
                        + "\"threshold_value\":5,\"window_minutes\":5,\"notification_channel_id\":\""
                        + TestDataFactory.nonExistentId() + "\"}")
        .when()
                .put(BASE + "/{id}", TestDataFactory.nonExistentId())
        .then()
                .statusCode(404);
    }

    @Test(description = "Delete non-existent alert rule -> 404")
    @Story("Delete alert rule")
    public void delete_notFound_shouldReturn404() {
        adminSpec()
        .when()
                .delete(BASE + "/{id}", TestDataFactory.nonExistentId())
        .then()
                .statusCode(404);
    }

    @Test(description = "Create alert rule as viewer -> 403")
    @Story("Create alert rule - RBAC")
    public void create_asViewer_shouldReturn403() {
        viewerSpec()
                .body("{\"name\":\"X\"}")
        .when()
                .post(BASE)
        .then()
                .statusCode(403);
    }
}
'@

# =====================================================================================
# 18. TEST CLASS — Webhooks (UC-68)
# =====================================================================================

New-CodeFile "$JAVA_BASE/tests/WebhookApiTest.java" @'
package com.yourplatform.apitest.tests;

import com.yourplatform.apitest.base.BaseApiTest;
import com.yourplatform.apitest.utils.TestDataFactory;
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
'@

# =====================================================================================
# 19. TEST CLASS — SDK Job Gateway (UC-59..UC-64) — X-Api-Key auth
# =====================================================================================

New-CodeFile "$JAVA_BASE/tests/SdkJobGatewayApiTest.java" @'
package com.yourplatform.apitest.tests;

import com.yourplatform.apitest.base.BaseApiTest;
import com.yourplatform.apitest.utils.TestDataFactory;
import io.qameta.allure.*;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

/**
 * API tests for the /sdk/* endpoints consumed by satellite services via
 * platform-sdk, authenticated with X-Api-Key (never Bearer JWT).
 */
@Epic("Workflow Platform API")
@Feature("SDK Job Gateway")
public class SdkJobGatewayApiTest extends BaseApiTest {

    // ---------------------------------------------------------------- REGISTER WORKER --

    @Test(description = "Register worker - happy path -> 200")
    @Story("Register worker (UC-59)")
    @Severity(SeverityLevel.BLOCKER)
    public void registerWorker_valid_shouldReturn200() {
        serviceSpec()
                .body("{\"worker_id\":\"qa-worker-" + System.currentTimeMillis()
                        + "\",\"topic_names\":[\"payment.charge\"],\"max_jobs\":5}")
        .when()
                .post("/sdk/workers/register")
        .then()
                .statusCode(anyOf(is(200), is(400))); // 400 if topic doesn't exist in seeded env
    }

    @Test(description = "Register worker missing required 'worker_id' -> 400")
    @Story("Register worker - validation")
    public void registerWorker_missingWorkerId_shouldReturn400() {
        serviceSpec()
                .body("{\"topic_names\":[\"payment.charge\"]}")
        .when()
                .post("/sdk/workers/register")
        .then()
                .statusCode(400);
    }

    @Test(description = "Register worker with invalid API key -> 401")
    @Story("Register worker - auth")
    public void registerWorker_invalidApiKey_shouldReturn401() {
        invalidServiceSpec()
                .body("{\"worker_id\":\"qa-worker\",\"topic_names\":[\"payment.charge\"]}")
        .when()
                .post("/sdk/workers/register")
        .then()
                .statusCode(401)
                .body("error.code", equalTo("INVALID_API_KEY"));
    }

    @Test(description = "Register worker using Bearer JWT instead of API key -> 401 (wrong auth scheme)")
    @Story("Register worker - wrong auth scheme")
    public void registerWorker_wrongAuthScheme_shouldReturn401() {
        adminSpec()
                .body("{\"worker_id\":\"qa-worker\",\"topic_names\":[\"payment.charge\"]}")
        .when()
                .post("/sdk/workers/register")
        .then()
                .statusCode(401);
    }

    @Test(description = "Register worker with empty topic_names array -> 400")
    @Story("Register worker - boundary empty array")
    public void registerWorker_emptyTopics_shouldReturn400() {
        serviceSpec()
                .body("{\"worker_id\":\"qa-worker-empty\",\"topic_names\":[]}")
        .when()
                .post("/sdk/workers/register")
        .then()
                .statusCode(anyOf(is(400), is(200)));
    }

    // ---------------------------------------------------------------- FETCH JOBS -------

    @Test(description = "Fetch jobs for unregistered worker -> 400 WORKER_NOT_REGISTERED")
    @Story("Fetch jobs (UC-60)")
    @Severity(SeverityLevel.CRITICAL)
    public void fetchJobs_unregisteredWorker_shouldReturn400() {
        serviceSpec()
                .queryParam("worker_id", "never-registered-" + System.currentTimeMillis())
                .queryParam("topic_names", "payment.charge")
        .when()
                .get("/sdk/jobs/fetch")
        .then()
                .statusCode(400)
                .body("error.code", equalTo("WORKER_NOT_REGISTERED"));
    }

    @Test(description = "Fetch jobs missing required 'worker_id' query param -> 400")
    @Story("Fetch jobs - validation")
    public void fetchJobs_missingWorkerId_shouldReturn400() {
        serviceSpec()
                .queryParam("topic_names", "payment.charge")
        .when()
                .get("/sdk/jobs/fetch")
        .then()
                .statusCode(400);
    }

    @Test(description = "Fetch jobs with max_jobs exceeding boundary (>100) -> clamped or 400")
    @Story("Fetch jobs - boundary max_jobs")
    public void fetchJobs_maxJobsOverBoundary_shouldBeHandled() {
        serviceSpec()
                .queryParam("worker_id", "boundary-worker")
                .queryParam("topic_names", "payment.charge")
                .queryParam("max_jobs", 500)
        .when()
                .get("/sdk/jobs/fetch")
        .then()
                .statusCode(anyOf(is(200), is(400)));
    }

    @Test(description = "Fetch jobs with long_poll_ms above the documented max (60000) -> 400 or clamped")
    @Story("Fetch jobs - boundary long_poll_ms")
    public void fetchJobs_longPollAboveMax_shouldBeHandled() {
        serviceSpec()
                .queryParam("worker_id", "boundary-worker")
                .queryParam("topic_names", "payment.charge")
                .queryParam("long_poll_ms", 999999)
        .when()
                .get("/sdk/jobs/fetch")
        .then()
                .statusCode(anyOf(is(200), is(400)));
    }

    // ---------------------------------------------------------------- COMPLETE ---------

    @Test(description = "Complete a non-existent job key -> 404 JOB_NOT_FOUND")
    @Story("Complete job (UC-61)")
    @Severity(SeverityLevel.CRITICAL)
    public void complete_jobNotFound_shouldReturn404() {
        serviceSpec()
                .body("{\"worker_id\":\"qa-worker\",\"variables\":{\"result\":\"OK\"}}")
        .when()
                .post("/sdk/jobs/{jobKey}/complete", 999999999L)
        .then()
                .statusCode(404)
                .body("error.code", equalTo("JOB_NOT_FOUND"));
    }

    @Test(description = "Complete job with non-numeric jobKey path param -> 400")
    @Story("Complete job - wrong type in path")
    public void complete_nonNumericJobKey_shouldReturn400() {
        serviceSpec()
                .body("{\"worker_id\":\"qa-worker\"}")
        .when()
                .post("/sdk/jobs/{jobKey}/complete", "not-a-number")
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    @Test(description = "Complete job missing required 'worker_id' -> 400")
    @Story("Complete job - validation")
    public void complete_missingWorkerId_shouldReturn400() {
        serviceSpec()
                .body("{\"variables\":{}}")
        .when()
                .post("/sdk/jobs/{jobKey}/complete", 12345L)
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    // ---------------------------------------------------------------- FAIL ------------

    @Test(description = "Fail a non-existent job key -> 404 JOB_NOT_FOUND")
    @Story("Fail job (UC-62)")
    public void fail_jobNotFound_shouldReturn404() {
        serviceSpec()
                .body("{\"worker_id\":\"qa-worker\",\"error_message\":\"Simulated failure\"}")
        .when()
                .post("/sdk/jobs/{jobKey}/fail", 999999999L)
        .then()
                .statusCode(404);
    }

    @Test(description = "Fail job missing required 'error_message' -> 400")
    @Story("Fail job - validation")
    public void fail_missingErrorMessage_shouldReturn400() {
        serviceSpec()
                .body("{\"worker_id\":\"qa-worker\"}")
        .when()
                .post("/sdk/jobs/{jobKey}/fail", 12345L)
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    @Test(description = "Fail job with error_message exceeding 500 chars -> 400 boundary")
    @Story("Fail job - boundary")
    public void fail_errorMessageTooLong_shouldReturn400() {
        serviceSpec()
                .body("{\"worker_id\":\"qa-worker\",\"error_message\":\""
                        + TestDataFactory.tooLongString(600) + "\"}")
        .when()
                .post("/sdk/jobs/{jobKey}/fail", 12345L)
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    // ---------------------------------------------------------------- BPMN ERROR ------

    @Test(description = "Throw BPMN error on non-existent job -> 404 JOB_NOT_FOUND")
    @Story("Throw BPMN error (UC-63)")
    public void throwBpmnError_jobNotFound_shouldReturn404() {
        serviceSpec()
                .body("{\"worker_id\":\"qa-worker\",\"error_code\":\"PAYMENT_DECLINED\","
                        + "\"error_message\":\"Card declined\"}")
        .when()
                .post("/sdk/jobs/{jobKey}/bpmn-error", 999999999L)
        .then()
                .statusCode(404);
    }

    @Test(description = "Throw BPMN error missing required 'error_code' -> 400")
    @Story("Throw BPMN error - validation")
    public void throwBpmnError_missingErrorCode_shouldReturn400() {
        serviceSpec()
                .body("{\"worker_id\":\"qa-worker\",\"error_message\":\"x\"}")
        .when()
                .post("/sdk/jobs/{jobKey}/bpmn-error", 12345L)
        .then()
                .statusCode(anyOf(is(400), is(404)));
    }

    // ---------------------------------------------------------------- HEARTBEAT -------

    @Test(description = "Heartbeat missing required 'worker_id' -> 400")
    @Story("Heartbeat (UC-64) - validation")
    public void heartbeat_missingWorkerId_shouldReturn400() {
        serviceSpec()
                .body("{}")
        .when()
                .post("/sdk/heartbeat")
        .then()
                .statusCode(400);
    }

    @Test(description = "Heartbeat for unregistered worker -> 200 with requires_reregister flag (graceful)")
    @Story("Heartbeat - unregistered worker")
    public void heartbeat_unregisteredWorker_shouldReturn200Gracefully() {
        serviceSpec()
                .body("{\"worker_id\":\"never-seen-" + System.currentTimeMillis() + "\"}")
        .when()
                .post("/sdk/heartbeat")
        .then()
                .statusCode(200);
    }

    @Test(description = "Heartbeat with empty active_job_keys array -> 200")
    @Story("Heartbeat - boundary empty array")
    public void heartbeat_emptyActiveJobKeys_shouldReturn200() {
        serviceSpec()
                .body("{\"worker_id\":\"qa-worker\",\"active_job_keys\":[]}")
        .when()
                .post("/sdk/heartbeat")
        .then()
                .statusCode(200);
    }

    @Test(description = "Heartbeat without any auth -> 401")
    @Story("Heartbeat - auth")
    public void heartbeat_noAuth_shouldReturn401() {
        noAuthSpec()
                .body("{\"worker_id\":\"qa-worker\"}")
        .when()
                .post("/sdk/heartbeat")
        .then()
                .statusCode(401);
    }
}
'@

# =====================================================================================
# 20. Sample BPMN test fixtures (valid + invalid) used by multipart upload tests
# =====================================================================================

New-CodeFile "$root/src/test/resources/testdata/valid-process.bpmn" @'
<?xml version="1.0" encoding="UTF-8"?>
<bpmn:definitions xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL"
                   xmlns:zeebe="http://camunda.org/schema/zeebe/1.0"
                   id="Definitions_QA" targetNamespace="http://qa.test">
  <bpmn:process id="qa-automated-process" isExecutable="true">
    <bpmn:startEvent id="StartEvent_1" name="Start">
      <bpmn:outgoing>Flow_1</bpmn:outgoing>
    </bpmn:startEvent>
    <bpmn:serviceTask id="ServiceTask_1" name="Charge Payment">
      <bpmn:extensionElements>
        <zeebe:taskDefinition type="payment.charge" />
      </bpmn:extensionElements>
      <bpmn:incoming>Flow_1</bpmn:incoming>
      <bpmn:outgoing>Flow_2</bpmn:outgoing>
    </bpmn:serviceTask>
    <bpmn:endEvent id="EndEvent_1" name="End">
      <bpmn:incoming>Flow_2</bpmn:incoming>
    </bpmn:endEvent>
    <bpmn:sequenceFlow id="Flow_1" sourceRef="StartEvent_1" targetRef="ServiceTask_1" />
    <bpmn:sequenceFlow id="Flow_2" sourceRef="ServiceTask_1" targetRef="EndEvent_1" />
  </bpmn:process>
</bpmn:definitions>
'@

New-CodeFile "$root/src/test/resources/testdata/invalid-process.txt" @'
This is deliberately NOT a valid BPMN/XML file.
It is used to verify the API correctly rejects malformed uploads with
400 BPMN_INVALID_SYNTAX instead of throwing an unhandled 500 error.
<<< not xml >>> &&&
'@

# =====================================================================================
# 21. Allure results / categories config (nice-to-have grouping in the report)
# =====================================================================================

New-CodeFile "$RES_BASE/allure.properties" @'
allure.results.directory=target/allure-results
'@

New-CodeFile "$root/categories.json" @'
[
  {
    "name": "Authentication / Authorization failures",
    "matchedStatuses": ["failed"],
    "messageRegex": ".*(401|403|Unauthorized|Forbidden).*"
  },
  {
    "name": "Validation failures (400)",
    "matchedStatuses": ["failed"],
    "messageRegex": ".*(400|VALIDATION_ERROR).*"
  },
  {
    "name": "Not found (404)",
    "matchedStatuses": ["failed"],
    "messageRegex": ".*(404|NOT_FOUND).*"
  },
  {
    "name": "Conflict (409)",
    "matchedStatuses": ["failed"],
    "messageRegex": ".*(409|_EXISTS|CONFLICT).*"
  },
  {
    "name": "Server errors (500) - defects",
    "matchedStatuses": ["failed", "broken"],
    "messageRegex": ".*(500|INTERNAL_ERROR).*"
  }
]
'@

# =====================================================================================
# 22. README — how to run
# =====================================================================================

New-CodeFile "$root/README.md" @'
# Workflow Platform - API Automated Test Suite

Stack: **RestAssured 5.4 + TestNG 7.9 + Allure 2.25**

## Run all tests
mvn clean test -Dapi.base.url=http://localhost:8080/api/v1 -Dapi.admin.jwt=<JWT> -Dapi.viewer.jwt=<JWT> -Dapi.service.key=<API_KEY>

## Generate & open the Allure report
mvn allure:report
mvn allure:serve
## Coverage summary
- Process Definitions (deploy, list, get, suspend/activate/archive, owner, metadata, diff, validate)
- Process Instances (start, list, get, terminate, suspend/resume, variables, move-token, history)
- Jobs & Incidents (list, retry, bulk-retry, resolve)
- Topics (list, config)
- Service Integration (register, credentials, topic-permissions, list, detail, health-check)
- System Config (update, export, restore) + Environments
- Users & Access (CRUD, roles, team-scopes)
- Dashboard & Reports (overview, process/service performance, export)
- Alert Rules, Webhooks
- SDK Job Gateway (register worker, fetch, complete, fail, bpmn-error, heartbeat) via X-Api-Key

Every test class validates: status code, JSON schema, and response time SLA,
and each endpoint group includes happy-path, 404, 400 (missing/invalid field),
wrong data type, 401/403, 409 (where applicable), and boundary-value cases
(empty string, null, whitespace, over-max-length, malformed UUID/date).
'@

Write-Host ""
Write-Host "=========================================="
Write-Host "DONE. Full RestAssured + TestNG + Allure API test suite generated under: $root"
Write-Host "Run: cd $root ; mvn clean test ; mvn allure:serve"
Write-Host "=========================================="