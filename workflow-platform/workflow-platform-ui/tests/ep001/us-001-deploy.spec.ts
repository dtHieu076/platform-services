// tests/ep001/us-001-deploy.spec.ts
// -----------------------------------------------------------------------------
// US-001: Triển khai BPMN mới. Cover 9 test case theo spec.
// -----------------------------------------------------------------------------

import { test, expect } from '../helpers/ep001-fixtures';
import {
    deployProcess,
    getProcessById,
    checkProcessKeyExists,
    listTeamIds,
    safeCleanupProcess,
} from '../helpers/api-helper';
import { buildValidBpmn, buildBrokenXmlBpmn, uniqueProcessId } from '../testdata/bpmn-factory';
import { writeStep, writeAssert, writeLog } from '../helpers/test-log-writer';
import { fillDeployFormAndSubmit } from '../helpers/deploy-form-helper';

// ---------------------------------------------------------------------------
// Track process đã tạo để cleanup afterEach
// ---------------------------------------------------------------------------
const createdIds: string[] = [];

test.afterEach(async ({ request, adminToken, correlationId, apiEnv }) => {
    const opts = { token: adminToken, correlationId, environment: apiEnv };
    while (createdIds.length) {
        const id = createdIds.pop()!;
        writeStep(`Cleanup: archive process ${id}`);
        await safeCleanupProcess(request, id, opts);
    }
});

test.describe('US-001 Deploy BPMN', () => {
    // =========================================================================
    // TC-001-01: Happy path qua UI
    // =========================================================================
    test('TC-001-01 Deploy BPMN mới thành công qua UI', async ({
        loggedInPage,
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const processKey = uniqueProcessId('qa-tc001-01');
        const bpmn = buildValidBpmn({ processId: processKey, serviceTaskTopic: 'payment.charge' });

        writeStep(`Deploy qua UI với processKey=${processKey}`);
        const id = await fillDeployFormAndSubmit(loggedInPage, {
            bpmnContent: bpmn,
            filename: `${processKey}.bpmn`,
            processName: `QA TC-001-01 ${processKey}`,
            changeSummary: 'Initial deploy v1',
        });
        createdIds.push(id);

        writeStep(`Verify GET /process-definitions/${id}`);
        const detail = await getProcessById(request, id, opts);
        expect(detail.status).toBe(200);
        expect(detail.body?.success).toBe(true);
        expect(detail.body?.data?.bpmnProcessId).toBe(processKey);
        expect(detail.body?.data?.status).toBe('active');
        expect(detail.body?.data?.latestVersion).toBe(1);
        writeAssert('Process detail chuẩn: version=1, status=active, key match', true);
    });

    // =========================================================================
    // TC-001-02: XML invalid
    // =========================================================================
    test('TC-001-02 Deploy fail khi XML broken', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length, 'Cần ít nhất 1 team để test').toBeGreaterThan(0);

        const broken = buildBrokenXmlBpmn();

        writeStep('Deploy với BPMN XML thiếu closing tag');
        const res = await deployProcess(
            request,
            {
                bpmnContent: broken,
                filename: 'broken.bpmn',
                name: 'QA TC-001-02',
                ownerTeamId: teams[0],
            },
            opts,
        );

        expect(res.status).toBe(400);
        expect(res.body?.success).toBe(false);
        expect(res.body?.error?.code).toBe('BPMN_INVALID_SYNTAX');
        writeAssert('Response 400 BPMN_INVALID_SYNTAX', true);

        writeStep('Verify không có bản ghi trong DB');
        const exists = await checkProcessKeyExists(request, 'invalid-key-broken', opts);
        expect(exists.body?.data?.exists).toBe(false);
        writeAssert('DB không có side-effect', true);
    });

    // =========================================================================
    // TC-001-03: Service Task thiếu job type
    // =========================================================================
    test('TC-001-03 Deploy fail khi Service Task thiếu job type', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const processKey = uniqueProcessId('qa-tc001-03');
        const bpmn = buildValidBpmn({ processId: processKey, omitTaskType: true });

        const res = await deployProcess(
            request,
            { bpmnContent: bpmn, filename: `${processKey}.bpmn`, name: 'QA TC-001-03', ownerTeamId: teams[0] },
            opts,
        );

        expect(res.status).toBe(400);
        expect(res.body?.error?.code).toBe('BPMN_MISSING_JOB_TYPE');
        expect(res.body?.error?.message).toMatch(/ServiceTask_1|taskDefinition/);
        writeAssert('Response 400 BPMN_MISSING_JOB_TYPE, message có elementId', true);

        const exists = await checkProcessKeyExists(request, processKey, opts);
        expect(exists.body?.data?.exists).toBe(false);
        writeAssert('DB không có process key này', true);
    });

    // =========================================================================
    // TC-001-04: Cross-team conflict
    // =========================================================================
    test('TC-001-04 Cross-team conflict bị chặn', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);

        if (teams.length < 2) {
            test.skip(true, `Chỉ có ${teams.length} team, cần ≥ 2 để test cross-team`);
            return;
        }

        const processKey = uniqueProcessId('qa-tc001-04');
        const bpmn = buildValidBpmn({ processId: processKey });

        writeStep(`Step 1: Deploy processKey=${processKey} vào team[0]=${teams[0]}`);
        const first = await deployProcess(
            request,
            { bpmnContent: bpmn, filename: `${processKey}.bpmn`, name: 'QA TC-001-04 team A', ownerTeamId: teams[0] },
            opts,
        );
        expect(first.status).toBe(201);
        const firstId = first.body?.data?.processDefinitionId;
        if (firstId) createdIds.push(firstId);
        writeAssert('Deploy team A thành công', true);

        writeStep(`Step 2: Cố deploy cùng key vào team[1]=${teams[1]}`);
        const second = await deployProcess(
            request,
            { bpmnContent: bpmn, filename: `${processKey}.bpmn`, name: 'QA TC-001-04 team B', ownerTeamId: teams[1] },
            opts,
        );

        expect(second.status).toBe(409);
        expect(second.body?.error?.code).toBe('PROCESS_KEY_OWNER_CONFLICT');
        writeAssert('Response 409 PROCESS_KEY_OWNER_CONFLICT', true);
    });

    // =========================================================================
    // TC-001-05: Same team same key → auto version
    // =========================================================================
    test('TC-001-05 Deploy lại cùng team → auto tăng version', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const processKey = uniqueProcessId('qa-tc001-05');
        const bpmn1 = buildValidBpmn({ processId: processKey, serviceTaskTopic: 'topic.v1' });
        const bpmn2 = buildValidBpmn({ processId: processKey, serviceTaskTopic: 'topic.v2' });

        writeStep('Step 1: Deploy v1');
        const r1 = await deployProcess(
            request,
            { bpmnContent: bpmn1, filename: `${processKey}.bpmn`, name: 'QA TC-001-05', ownerTeamId: teams[0] },
            opts,
        );
        expect(r1.status).toBe(201);
        expect(r1.body?.data?.versionNumber).toBe(1);
        const id = r1.body.data.processDefinitionId;
        createdIds.push(id);
        writeAssert('v1 deploy OK', true);

        writeStep('Step 2: Deploy lại cùng key → v2');
        const r2 = await deployProcess(
            request,
            {
                bpmnContent: bpmn2,
                filename: `${processKey}.bpmn`,
                name: 'QA TC-001-05',
                ownerTeamId: teams[0],
                changeSummary: 'Update to v2',
            },
            opts,
        );
        expect(r2.status).toBe(201);
        expect(r2.body?.data?.versionNumber).toBe(2);
        expect(r2.body?.data?.processDefinitionId).toBe(id);
        writeAssert('v2 deploy OK, cùng processDefinitionId, versionNumber=2', true);
    });

    // =========================================================================
    // TC-001-06: File > 10MB
    // =========================================================================
    test('TC-001-06 Deploy fail khi file > 10MB', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        // Sinh BPMN ~10.5MB bằng cách nhồi comment thật lớn
        const processKey = uniqueProcessId('qa-tc001-06');
        const filler = '<!-- ' + 'A'.repeat(10.5 * 1024 * 1024) + ' -->';
        const bigBpmn = buildValidBpmn({ processId: processKey }).replace(
            '<bpmn:process',
            `${filler}\n<bpmn:process`,
        );
        writeLog(`[INFO] Size file: ${(bigBpmn.length / 1024 / 1024).toFixed(2)} MB`);

        const res = await deployProcess(
            request,
            { bpmnContent: bigBpmn, filename: `${processKey}.bpmn`, name: 'QA TC-001-06', ownerTeamId: teams[0] },
            opts,
        );

        // Spring Boot mặc định chặn multipart > 10MB → thường trả 400 hoặc 413
        expect([400, 413]).toContain(res.status);
        writeAssert(`Response bị chặn (${res.status})`, true);
    });

    // =========================================================================
    // TC-001-07: Skip - Không có user Viewer
    // =========================================================================
    test('TC-001-07 Viewer không được deploy (SKIP - chưa có user Viewer)', async () => {
        test.skip(true, 'Môi trường test chưa cấu hình user role=viewer');
    });

    // =========================================================================
    // TC-001-08: File rỗng
    // =========================================================================
    test('TC-001-08 Deploy fail khi file rỗng 0 byte', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const res = await deployProcess(
            request,
            { bpmnContent: '', filename: 'empty.bpmn', name: 'QA TC-001-08', ownerTeamId: teams[0] },
            opts,
        );

        expect(res.status).toBe(400);
        expect(res.body?.error?.code).toMatch(/BPMN_INVALID_SYNTAX|VALIDATION_ERROR/);
        writeAssert('Response 400 khi upload file rỗng', true);
    });

    // =========================================================================
    // TC-001-09: Thiếu metadata bắt buộc
    // =========================================================================
    test('TC-001-09 Deploy fail khi thiếu ownerTeamId', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const processKey = uniqueProcessId('qa-tc001-09');
        const bpmn = buildValidBpmn({ processId: processKey });

        // Cố tình KHÔNG truyền ownerTeamId
        const res = await deployProcess(
            request,
            { bpmnContent: bpmn, filename: `${processKey}.bpmn`, name: 'QA TC-001-09', ownerTeamId: null },
            opts,
        );

        // Backend có thể trả VALIDATION_ERROR (thiếu team) hoặc TEAM_NOT_FOUND (team null)
        expect([400, 404]).toContain(res.status);
        expect(res.body?.success).toBe(false);
        writeAssert(`Response error code=${res.body?.error?.code}`, true);
    });
});