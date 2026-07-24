// tests/ep001/us-008-owner.spec.ts
// -----------------------------------------------------------------------------
// US-008: Đổi team sở hữu. Cover 6 TC.
// -----------------------------------------------------------------------------

import { test, expect } from '../helpers/ep001-fixtures';
import {
    changeOwner,
    getProcessById,
    listTeamIds,
    safeCleanupProcess,
    seedProcess,
    archiveProcess,
} from '../helpers/api-helper';
import { openDetailPage } from '../helpers/detail-page-helper';
import { openOwnerModal, submitOwner } from '../helpers/lifecycle-modal-helper';
import { writeStep, writeAssert } from '../helpers/test-log-writer';

const createdIds: string[] = [];

test.afterEach(async ({ request, adminToken, correlationId, apiEnv }) => {
    const opts = { token: adminToken, correlationId, environment: apiEnv };
    while (createdIds.length) {
        const id = createdIds.pop()!;
        await safeCleanupProcess(request, id, opts);
    }
});

test.describe('US-008 Change Owner Team', () => {
    // =========================================================================
    // TC-008-01: Change owner thành công qua API
    // =========================================================================
    test('TC-008-01 Change owner từ team A → team B', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);

        if (teams.length < 2) {
            test.skip(true, `Chỉ có ${teams.length} team, cần ≥ 2 để test change owner`);
            return;
        }

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc008-01', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        const res = await changeOwner(request, seeded.id, teams[1], opts);
        expect(res.status).toBe(200);
        expect(res.body?.data?.ownerTeamId).toBe(teams[1]);
        writeAssert('Change owner response ownerTeamId=team[1]', true);

        const detail = await getProcessById(request, seeded.id, opts);
        expect(detail.body?.data?.ownerTeamId).toBe(teams[1]);
        writeAssert('Detail phản ánh team mới', true);
    });

    // =========================================================================
    // TC-008-02: Team không tồn tại → 404
    // =========================================================================
    test('TC-008-02 Change owner với team không tồn tại → 404', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc008-02', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        const fakeTeamId = '00000000-0000-0000-0000-000000009999';
        const res = await changeOwner(request, seeded.id, fakeTeamId, opts);
        expect(res.status).toBe(404);
        expect(res.body?.error?.code).toBe('TEAM_NOT_FOUND');
        writeAssert('Response 404 TEAM_NOT_FOUND', true);
    });

    // =========================================================================
    // TC-008-03: Change owner không ảnh hưởng versions/instance count
    // =========================================================================
    test('TC-008-03 Change owner không mất version history', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);

        if (teams.length < 2) {
            test.skip(true, 'Cần ≥ 2 team');
            return;
        }

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc008-03', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        const beforeDetail = await getProcessById(request, seeded.id, opts);
        const versionsBefore = beforeDetail.body?.data?.versions?.length ?? 0;

        await changeOwner(request, seeded.id, teams[1], opts);

        const afterDetail = await getProcessById(request, seeded.id, opts);
        expect(afterDetail.body?.data?.versions?.length).toBe(versionsBefore);
        expect(afterDetail.body?.data?.latestVersion).toBe(1);
        writeAssert(`Số version giữ nguyên = ${versionsBefore}`, true);
    });

    // =========================================================================
    // TC-008-04: SKIP - chỉ có Admin
    // =========================================================================
    test('TC-008-04 Chỉ Platform Admin (SKIP)', async () => {
        test.skip(true, 'Chỉ có Platform Admin để test');
    });

    // =========================================================================
    // TC-008-05: Change owner về chính team hiện tại
    // =========================================================================
    test('TC-008-05 Change owner về team hiện tại (idempotent)', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc008-05', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        const res = await changeOwner(request, seeded.id, teams[0], opts);
        expect(res.status).toBe(200);
        expect(res.body?.data?.ownerTeamId).toBe(teams[0]);
        writeAssert('Change owner về chính team hiện tại → 200 no-op', true);
    });

    // =========================================================================
    // TC-008-06: UI submit change owner
    // =========================================================================
    test('TC-008-06 UI submit change owner modal thành công', async ({
        loggedInPage,
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);

        if (teams.length < 2) {
            test.skip(true, 'Cần ≥ 2 team để test UI change owner');
            return;
        }

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc008-06', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        await openDetailPage(loggedInPage, seeded.id);
        await openOwnerModal(loggedInPage);
        await submitOwner(loggedInPage, teams[1]);

        // Đợi modal đóng + refresh
        await loggedInPage.waitForTimeout(1000);

        const detail = await getProcessById(request, seeded.id, opts);
        expect(detail.body?.data?.ownerTeamId).toBe(teams[1]);
        writeAssert('UI change owner OK, reflect qua API', true);
    });
});