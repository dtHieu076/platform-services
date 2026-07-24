// tests/ep001/us-e1-011-migrate.spec.ts
// -----------------------------------------------------------------------------
// US-E1-011: Batch Migration. Cover 8 TC.
// -----------------------------------------------------------------------------

import { test, expect } from '../helpers/ep001-fixtures';
import {
    migrateInstances,
    listTeamIds,
    safeCleanupProcess,
    seedProcess,
    seedProcessWithTwoVersions,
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

test.describe('US-E1-011 Batch Migration', () => {
    // =========================================================================
    // TC-E1-011-01: Migrate tạo background job (async 202)
    // =========================================================================
    test('TC-E1-011-01 POST /migrate → 202 + background job created', async ({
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
            { keyPrefix: 'qa-tce011-01', ownerTeamId: teams[0] },
            opts,
        );
        createdIds.push(seeded.id);

        const res = await migrateInstances(request, seeded.id, { targetVersion: 2 }, opts);
        expect([200, 202]).toContain(res.status);
        expect(res.body?.success).toBe(true);
        expect(res.body?.data).toHaveProperty('id');
        expect(res.body?.data?.jobType).toBe('instance_migrate');
        expect(['queued', 'running', 'completed']).toContain(res.body?.data?.status);
        writeAssert(`Migrate response ${res.status} + jobType=instance_migrate`, true);
    });

    // =========================================================================
    // TC-E1-011-02: Always async - không có sync path
    // =========================================================================
    test('TC-E1-011-02 Migrate luôn async dù không có instance', async ({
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
            { keyPrefix: 'qa-tce011-02', ownerTeamId: teams[0] },
            opts,
        );
        createdIds.push(seeded.id);

        const res = await migrateInstances(request, seeded.id, { targetVersion: 2 }, opts);
        expect([200, 202]).toContain(res.status);
        expect(res.body?.data?.id).toBeTruthy();
        // Kể cả không có instance nào, response vẫn có job_id async
        writeAssert('Migrate response luôn có job_id (async)', true);
    });

    // =========================================================================
    // TC-E1-011-03: SKIP - polling BackgroundJob endpoint
    // =========================================================================
    test('TC-E1-011-03 Polling GET /background-jobs/{id} (SKIP - endpoint chưa expose)', async () => {
        test.skip(true, 'Endpoint GET /api/v1/background-jobs/{id} chưa lộ trong controller EP-001');
    });

    // =========================================================================
    // TC-E1-011-04: SKIP - cancel job endpoint
    // =========================================================================
    test('TC-E1-011-04 Cancel background job (SKIP - endpoint chưa expose)', async () => {
        test.skip(true, 'Endpoint POST /api/v1/background-jobs/{id}/cancel chưa impl trong controller');
    });

    // =========================================================================
    // TC-E1-011-05: SKIP - depend on TC-04
    // =========================================================================
    test('TC-E1-011-05 Hủy job đang running (SKIP)', async () => {
        test.skip(true, 'Phụ thuộc TC-04 (cancel endpoint chưa có)');
    });

    // =========================================================================
    // TC-E1-011-06: SKIP - partial failure cần instance thật trên Zeebe
    // =========================================================================
    test('TC-E1-011-06 Partial failure (SKIP - cần instance thật trên Zeebe)', async () => {
        test.skip(true, 'Cần seed instance đang chạy trên Zeebe để test partial failure');
    });

    // =========================================================================
    // TC-E1-011-07: SKIP - chưa có user Viewer
    // =========================================================================
    test('TC-E1-011-07 Viewer không được migrate (SKIP - chưa có Viewer)', async () => {
        test.skip(true, 'Chưa có user role viewer');
    });

    // =========================================================================
    // TC-E1-011-08: Migrate với targetVersion không tồn tại → reject
    // =========================================================================
    test('TC-E1-011-08 Migrate với targetVersion không tồn tại → error', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(
            request,
            { keyPrefix: 'qa-tce011-08', ownerTeamId: teams[0] },
            opts,
        );
        createdIds.push(seeded.id);

        writeStep('Chỉ có v1, cố migrate về targetVersion=99');
        const res = await migrateInstances(request, seeded.id, { targetVersion: 99 }, opts);

        // Backend impl:
        // - Gọi migratePreflight() → tìm version 99 → không thấy → throw VERSION_NOT_FOUND (404)
        // - Hoặc trả MIGRATION_MAPPING_INCOMPLETE (422) tuỳ luồng
        expect([400, 404, 422]).toContain(res.status);
        expect(res.body?.success).toBe(false);
        writeAssert(`Response ${res.status} khi targetVersion không tồn tại`, true);
    });
});