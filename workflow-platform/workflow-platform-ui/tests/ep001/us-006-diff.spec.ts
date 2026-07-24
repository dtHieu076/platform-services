// tests/ep001/us-006-diff.spec.ts
// -----------------------------------------------------------------------------
// US-006: Diff BPMN 2 version. Cover 6 TC.
// -----------------------------------------------------------------------------

import { test, expect } from '../helpers/ep001-fixtures';
import {
    diffVersions,
    listTeamIds,
    safeCleanupProcess,
    seedProcess,
    seedProcessWithTwoVersions,
} from '../helpers/api-helper';
import { openDetailPage } from '../helpers/detail-page-helper';
import { openDiffModal, submitDiff } from '../helpers/lifecycle-modal-helper';
import { writeStep, writeAssert } from '../helpers/test-log-writer';

const createdIds: string[] = [];

test.afterEach(async ({ request, adminToken, correlationId, apiEnv }) => {
    const opts = { token: adminToken, correlationId, environment: apiEnv };
    while (createdIds.length) {
        const id = createdIds.pop()!;
        await safeCleanupProcess(request, id, opts);
    }
});

test.describe('US-006 Diff Versions', () => {
    // =========================================================================
    // TC-006-01: Diff 2 version với topic khác nhau
    // =========================================================================
    test('TC-006-01 Diff v1 vs v2 khác topic → response có schema đầy đủ', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcessWithTwoVersions(
            request,
            { keyPrefix: 'qa-tc006-01', ownerTeamId: teams[0], v2ServiceTaskTopic: 'diff.v2.topic' },
            opts,
        );
        createdIds.push(seeded.id);

        const res = await diffVersions(request, seeded.id, 1, 2, opts);
        expect(res.status).toBe(200);
        expect(res.body?.success).toBe(true);

        const d = res.body.data;
        expect(d.fromVersion).toBe(1);
        expect(d.toVersion).toBe(2);
        expect(Array.isArray(d.addedElements)).toBe(true);
        expect(Array.isArray(d.removedElements)).toBe(true);
        expect(Array.isArray(d.modifiedElements)).toBe(true);
        expect(Array.isArray(d.sequenceFlowChanges)).toBe(true);
        writeAssert('Diff response có đủ 4 mảng: added/removed/modified/sequenceFlow', true);
    });

    // =========================================================================
    // TC-006-02: Diff 2 version giống hệt → không có khác biệt element
    // =========================================================================
    test('TC-006-02 Diff v1 vs v2 giống hệt → added/removed rỗng', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        // Seed 2 version với cùng nội dung BPMN (cùng topic)
        const seeded = await seedProcessWithTwoVersions(
            request,
            {
                keyPrefix: 'qa-tc006-02',
                ownerTeamId: teams[0],
                serviceTaskTopic: 'same.topic',
                v2ServiceTaskTopic: 'same.topic',
            },
            opts,
        );
        createdIds.push(seeded.id);

        const res = await diffVersions(request, seeded.id, 1, 2, opts);
        expect(res.status).toBe(200);

        const d = res.body.data;
        expect(d.addedElements).toHaveLength(0);
        expect(d.removedElements).toHaveLength(0);
        writeAssert('Diff giống hệt → added=[] và removed=[]', true);
    });

    // =========================================================================
    // TC-006-03: Version không tồn tại → 404
    // =========================================================================
    test('TC-006-03 Diff với version không tồn tại → 404', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc006-03', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        const res = await diffVersions(request, seeded.id, 1, 99, opts);
        expect(res.status).toBe(404);
        expect(res.body?.error?.code).toBe('VERSION_NOT_FOUND');
        writeAssert('Response 404 VERSION_NOT_FOUND', true);
    });

    // =========================================================================
    // TC-006-04: Modified element type - SKIP (backend hiện tại chỉ diff theo id/name/type)
    // =========================================================================
    test('TC-006-04 Modified element đổi loại (SKIP - cần BPMN đổi type element)', async () => {
        test.skip(true, 'BPMN factory hiện chỉ sinh 1 template cố định, chưa hỗ trợ đổi type element');
    });

    // =========================================================================
    // TC-006-05: SKIP - scope RBAC
    // =========================================================================
    test('TC-006-05 Diff process ngoài scope (SKIP - chỉ có Admin)', async () => {
        test.skip(true, 'Chỉ có Platform Admin');
    });

    // =========================================================================
    // TC-006-06: Diff on-the-fly, không cache DB
    // =========================================================================
    test('TC-006-06 Diff nhiều lần trả kết quả nhất quán', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcessWithTwoVersions(
            request,
            { keyPrefix: 'qa-tc006-06', ownerTeamId: teams[0] },
            opts,
        );
        createdIds.push(seeded.id);

        writeStep('Call diff 3 lần liên tục');
        const r1 = await diffVersions(request, seeded.id, 1, 2, opts);
        const r2 = await diffVersions(request, seeded.id, 1, 2, opts);
        const r3 = await diffVersions(request, seeded.id, 1, 2, opts);

        expect(r1.status).toBe(200);
        expect(r2.status).toBe(200);
        expect(r3.status).toBe(200);

        // 3 kết quả phải giống nhau (on-the-fly nhưng deterministic)
        expect(JSON.stringify(r1.body.data)).toBe(JSON.stringify(r2.body.data));
        expect(JSON.stringify(r2.body.data)).toBe(JSON.stringify(r3.body.data));
        writeAssert('3 lần diff cho kết quả giống nhau, on-the-fly deterministic', true);
    });
});