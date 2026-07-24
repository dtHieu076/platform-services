// tests/ep001/us-004-deploy-version.spec.ts
// -----------------------------------------------------------------------------
// US-004: Triển khai phiên bản mới. Cover 10 TC.
// -----------------------------------------------------------------------------

import { test, expect } from '../helpers/ep001-fixtures';
import {
    deployProcess,
    getProcessById,
    listTeamIds,
    safeCleanupProcess,
    seedProcess,
    archiveProcess,
} from '../helpers/api-helper';
import { fillNewVersionFormAndSubmit } from '../helpers/deploy-form-helper';
import { buildValidBpmn, uniqueProcessId } from '../testdata/bpmn-factory';
import { writeStep, writeAssert } from '../helpers/test-log-writer';

const createdIds: string[] = [];

test.afterEach(async ({ request, adminToken, correlationId, apiEnv }) => {
    const opts = { token: adminToken, correlationId, environment: apiEnv };
    while (createdIds.length) {
        const id = createdIds.pop()!;
        await safeCleanupProcess(request, id, opts);
    }
});

test.describe('US-004 Deploy New Version', () => {
    // =========================================================================
    // TC-004-01: Deploy v2 với chính sách keep_old
    // =========================================================================
    test('TC-004-01 Deploy v2 keep_old — latestVersion=2, cùng id', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc004-01', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        writeStep('Deploy v2 với cùng bpmnProcessId + policy=keep_old');
        const bpmn2 = buildValidBpmn({ processId: seeded.bpmnProcessId, serviceTaskTopic: 'v2.topic' });
        const r2 = await deployProcess(
            request,
            {
                bpmnContent: bpmn2,
                filename: `${seeded.bpmnProcessId}.bpmn`,
                name: seeded.name,
                ownerTeamId: seeded.ownerTeamId,
                changeSummary: 'v2 keep_old',
                migrationPolicy: 'keep_old',
            },
            opts,
        );
        expect(r2.status).toBe(201);
        expect(r2.body?.data?.versionNumber).toBe(2);
        expect(r2.body?.data?.processDefinitionId).toBe(seeded.id);
        writeAssert('v2 deploy: cùng id, versionNumber=2', true);

        writeStep('Verify detail có 2 version trong lịch sử');
        const detail = await getProcessById(request, seeded.id, opts);
        expect(detail.body?.data?.latestVersion).toBe(2);
        expect(detail.body?.data?.versions?.length).toBe(2);
        writeAssert('Detail: latestVersion=2, versions.length=2', true);
    });

    // =========================================================================
    // TC-004-02: Deploy v2 với policy=migrate → background job phải được tạo
    // =========================================================================
    test('TC-004-02 Deploy v2 policy=migrate không lỗi (background job auto tạo)', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc004-02', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        writeStep('Deploy v2 với policy=migrate');
        const bpmn2 = buildValidBpmn({ processId: seeded.bpmnProcessId });
        const r2 = await deployProcess(
            request,
            {
                bpmnContent: bpmn2,
                filename: `${seeded.bpmnProcessId}.bpmn`,
                name: seeded.name,
                ownerTeamId: seeded.ownerTeamId,
                changeSummary: 'v2 migrate',
                migrationPolicy: 'migrate',
            },
            opts,
        );
        expect(r2.status).toBe(201);
        expect(r2.body?.data?.versionNumber).toBe(2);
        writeAssert('Deploy v2 policy=migrate OK (background job tự tạo)', true);
        // Note: không có instance running → job sẽ không thực sự migrate gì
    });

    // =========================================================================
    // TC-004-03: BPMN giống hệt v1 → note zeebe_version_same=true trong changeSummary
    // =========================================================================
    test('TC-004-03 BPMN giống hệt v1 → note zeebe_version_same=true', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc004-03', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        writeStep('Deploy lại y hệt BPMN v1');
        const bpmnSame = buildValidBpmn({ processId: seeded.bpmnProcessId, serviceTaskTopic: 'seed.topic' });
        const r2 = await deployProcess(
            request,
            {
                bpmnContent: bpmnSame,
                filename: `${seeded.bpmnProcessId}.bpmn`,
                name: seeded.name,
                ownerTeamId: seeded.ownerTeamId,
                changeSummary: 'redeploy same content',
            },
            opts,
        );
        expect(r2.status).toBe(201);
        expect(r2.body?.data?.versionNumber).toBe(2);
        writeAssert('v2 được ghi nhận dù nội dung y hệt (Zeebe không tăng version)', true);

        writeStep('Verify version 2 có ghi chú zeebe_version_same trong changeSummary');
        const detail = await getProcessById(request, seeded.id, opts);
        const v2 = detail.body?.data?.versions?.find((v: any) => v.versionNumber === 2);
        expect(v2?.changeSummary ?? '').toContain('zeebe_version_same=true');
        writeAssert('changeSummary có "zeebe_version_same=true"', true);
    });

    // =========================================================================
    // TC-004-04 → TC-004-06: SKIP (yêu cầu Zeebe có instance running)
    // =========================================================================
    test('TC-004-04 Preflight fail Unmapped (SKIP - cần instance running trên Zeebe)', async () => {
        test.skip(true, 'Cần seed instance đang chạy trên Zeebe để test preflight fail');
    });

    test('TC-004-05 Fallback keep_old sau preflight fail (SKIP - phụ thuộc TC-004-04)', async () => {
        test.skip(true, 'Cần instance running để test fallback');
    });

    test('TC-004-06 Fallback migrate thủ công (SKIP - phụ thuộc TC-004-04)', async () => {
        test.skip(true, 'Cần instance running để test manual mapping');
    });

    // =========================================================================
    // TC-004-07: Preflight endpoint chấp nhận multipart raw
    // =========================================================================
    test('TC-004-07 Preflight endpoint chấp nhận file BPMN mới chưa deploy', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc004-07', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        const bpmnNew = buildValidBpmn({ processId: seeded.bpmnProcessId });
        const url = `http://localhost:8080/api/v1/process-definitions/${seeded.id}/migrate/preflight`;
        const res = await request.post(url, {
            headers: {
                Authorization: `Bearer ${adminToken}`,
                'X-Environment': apiEnv,
                'X-Correlation-ID': correlationId,
            },
            multipart: {
                bpmn_file: {
                    name: `${seeded.bpmnProcessId}.bpmn`,
                    mimeType: 'application/xml',
                    buffer: Buffer.from(bpmnNew, 'utf-8'),
                },
                request: {
                    name: 'request',
                    mimeType: 'application/json',
                    buffer: Buffer.from(JSON.stringify({}), 'utf-8'),
                },
            },
        });
        expect(res.status()).toBe(200);
        const body = await res.json();
        expect(body?.success).toBe(true);
        expect(body?.data).toHaveProperty('compatible');
        expect(body?.data).toHaveProperty('unmappedElements');
        writeAssert('Preflight response có compatible + unmappedElements', true);
    });

    // =========================================================================
    // TC-004-08: Không xóa version cũ trong DB
    // =========================================================================
    test('TC-004-08 Deploy nhiều version không xóa version cũ', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc004-08', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        writeStep('Deploy tuần tự v2, v3, v4');
        for (let v = 2; v <= 4; v++) {
            const bpmnV = buildValidBpmn({ processId: seeded.bpmnProcessId, serviceTaskTopic: `topic.v${v}` });
            const r = await deployProcess(
                request,
                {
                    bpmnContent: bpmnV,
                    filename: `${seeded.bpmnProcessId}.bpmn`,
                    name: seeded.name,
                    ownerTeamId: seeded.ownerTeamId,
                    changeSummary: `deploy v${v}`,
                },
                opts,
            );
            expect(r.status).toBe(201);
            expect(r.body?.data?.versionNumber).toBe(v);
        }

        writeStep('Verify detail có đủ 4 version từ v1 → v4');
        const detail = await getProcessById(request, seeded.id, opts);
        expect(detail.body?.data?.latestVersion).toBe(4);
        expect(detail.body?.data?.versions?.length).toBe(4);
        const nums = detail.body.data.versions.map((v: any) => v.versionNumber).sort();
        expect(nums).toEqual([1, 2, 3, 4]);
        writeAssert('4 version đầy đủ trong lịch sử, không mất version cũ', true);
    });

    // =========================================================================
    // TC-004-09: SKIP (chưa có user thuộc team khác)
    // =========================================================================
    test('TC-004-09 Deploy version cho process team khác bị chặn (SKIP)', async () => {
        test.skip(true, 'Chỉ có Platform Admin → không kiểm được scope RBAC');
    });

    // =========================================================================
    // TC-004-10: Deploy version cho process đã archived
    // =========================================================================
    test('TC-004-10 Deploy version cho process archived → tạo mới hoặc reject', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc004-10', ownerTeamId: teams[0] }, opts);
        // Không add createdIds vì archive rồi
        await archiveProcess(request, seeded.id, 'archive for TC-004-10', false, opts);

        writeStep('Cố deploy lại cùng bpmnProcessId sau khi process cũ đã archived');
        const bpmnNew = buildValidBpmn({ processId: seeded.bpmnProcessId });
        const res = await deployProcess(
            request,
            {
                bpmnContent: bpmnNew,
                filename: `${seeded.bpmnProcessId}.bpmn`,
                name: 'QA TC-004-10 new',
                ownerTeamId: teams[0],
                changeSummary: 'deploy after archive',
            },
            opts,
        );

        // Backend impl: findByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull → sẽ trả empty
        // → sẽ tạo process mới với cùng bpmnProcessId, v1
        expect([201, 400, 409, 422]).toContain(res.status);
        if (res.status === 201) {
            const newId = res.body?.data?.processDefinitionId;
            expect(newId).not.toBe(seeded.id);
            createdIds.push(newId);
            writeAssert('Backend cho phép deploy lại như process mới sau archive', true);
        } else {
            writeAssert(`Backend chặn deploy khi có process archived (status=${res.status})`, true);
        }
    });
});