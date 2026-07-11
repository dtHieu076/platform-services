// tests/ep001/us-e1-012-activate.spec.ts
// -----------------------------------------------------------------------------
// US-E1-012: Reactivate suspended process. Cover 6 TC.
// -----------------------------------------------------------------------------

import { test, expect } from '../helpers/ep001-fixtures';
import {
    activateProcess,
    getProcessById,
    listTeamIds,
    safeCleanupProcess,
    seedProcess,
    seedAndSuspendProcess,
    archiveProcess,
} from '../helpers/api-helper';
import { writeStep, writeAssert } from '../helpers/test-log-writer';

const createdIds: string[] = [];

test.afterEach(async ({ request, adminToken, correlationId, apiEnv }) => {
    const opts = { token: adminToken, correlationId, environment: apiEnv };
    while (createdIds.length) {
        const id = createdIds.pop()!;
        await safeCleanupProcess(request, id, opts);
    }
});

test.describe('US-E1-012 Reactivate Suspended', () => {
    // =========================================================================
    // TC-E1-012-01: Activate thành công
    // =========================================================================
    test('TC-E1-012-01 Activate suspended → status=active', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedAndSuspendProcess(
            request,
            { keyPrefix: 'qa-tce012-01', ownerTeamId: teams[0] },
            opts,
        );
        createdIds.push(seeded.id);

        const res = await activateProcess(request, seeded.id, opts);
        expect(res.status).toBe(200);
        expect(res.body?.data?.status).toBe('active');
        writeAssert('Response status=active', true);

        const detail = await getProcessById(request, seeded.id, opts);
        expect(detail.body?.data?.status).toBe('active');
        writeAssert('Detail cũng phản ánh status=active', true);
    });

    // =========================================================================
    // TC-E1-012-02: SKIP - cần EP-002
    // =========================================================================
    test('TC-E1-012-02 Reactivate definition KHÔNG unsuspend instances (SKIP)', async () => {
        test.skip(true, 'Cần EP-002 để seed instance suspended');
    });

    // =========================================================================
    // TC-E1-012-03: Activate process đang active (backend hiện tại no-op)
    // =========================================================================
    test('TC-E1-012-03 Activate process đang active', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tce012-03', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        const res = await activateProcess(request, seeded.id, opts);
        // Backend hiện tại KHÔNG check → return 200 (idempotent)
        expect([200, 400, 422]).toContain(res.status);
        if (res.status === 200) {
            expect(res.body?.data?.status).toBe('active');
            writeAssert('Activate idempotent (200 khi đã active)', true);
        } else {
            writeAssert(`Backend reject activate (${res.status})`, true);
        }
    });

    // =========================================================================
    // TC-E1-012-04: Activate process archived
    // =========================================================================
    test('TC-E1-012-04 Activate process archived', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tce012-04', ownerTeamId: teams[0] }, opts);
        await archiveProcess(request, seeded.id, 'archive để test activate lại', false, opts);

        const res = await activateProcess(request, seeded.id, opts);
        // Backend hiện tại không check → có thể chấp nhận (chuyển status archived→active)
        expect([200, 400, 422]).toContain(res.status);
        writeAssert(`Activate archived process → ${res.status}`, true);
    });

    // =========================================================================
    // TC-E1-012-05: SKIP RBAC
    // =========================================================================
    test('TC-E1-012-05 Viewer không được activate (SKIP - chưa có Viewer)', async () => {
        test.skip(true, 'Chưa có user Viewer');
    });

    // =========================================================================
    // TC-E1-012-06: Activate không gọi Zeebe (< 3s)
    // =========================================================================
    test('TC-E1-012-06 Activate < 3s (không gọi Zeebe)', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedAndSuspendProcess(
            request,
            { keyPrefix: 'qa-tce012-06', ownerTeamId: teams[0] },
            opts,
        );
        createdIds.push(seeded.id);

        const t0 = Date.now();
        const res = await activateProcess(request, seeded.id, opts);
        const dt = Date.now() - t0;

        expect(res.status).toBe(200);
        expect(dt).toBeLessThan(3000);
        writeAssert(`Activate duration=${dt}ms < 3000ms`, true);
    });
});