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
