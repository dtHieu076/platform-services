// tests/ep001/us-007-archive.spec.ts
// -----------------------------------------------------------------------------
// US-007: Archive + Force Archive. Cover 11 TC.
// -----------------------------------------------------------------------------

import { test, expect } from '../helpers/ep001-fixtures';
import {
    archiveProcess,
    getProcessById,
    listTeamIds,
    safeCleanupProcess,
    seedProcess,
    listProcesses,
} from '../helpers/api-helper';
import { openDetailPage } from '../helpers/detail-page-helper';
import { openArchiveModal, submitArchive } from '../helpers/lifecycle-modal-helper';
import { writeStep, writeAssert } from '../helpers/test-log-writer';

const createdIds: string[] = [];

test.afterEach(async ({ request, adminToken, correlationId, apiEnv }) => {
    const opts = { token: adminToken, correlationId, environment: apiEnv };
    while (createdIds.length) {
        const id = createdIds.pop()!;
        await safeCleanupProcess(request, id, opts);
    }
});

test.describe('US-007 Archive Definition', () => {
    // =========================================================================
    // TC-007-01: Archive thành công qua API
    // =========================================================================
    test('TC-007-01 Archive process không có instance → status=archived', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc007-01', ownerTeamId: teams[0] }, opts);
        // Không push createdIds vì sẽ archive
        const status = await archiveProcess(request, seeded.id, 'End of life 2026', false, opts);
        expect(status).toBe(200);

        const detail = await getProcessById(request, seeded.id, opts);
        expect(detail.body?.data?.status).toBe('archived');
        expect(detail.body?.data?.archivedAt).toBeTruthy();
        expect(detail.body?.data?.archivedReason).toContain('End of life');
        writeAssert('Process status=archived, archivedAt set, reason đúng', true);
    });

    // =========================================================================
    // TC-007-02: Reason động — verify được truyền vào backend
    // =========================================================================
    test('TC-007-02 Archive reason được lưu đúng theo input (không hard-code)', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc007-02', ownerTeamId: teams[0] }, opts);
        const customReason = `Custom archive reason ${Date.now()}`;
        await archiveProcess(request, seeded.id, customReason, false, opts);

        const detail = await getProcessById(request, seeded.id, opts);
        expect(detail.body?.data?.archivedReason).toBe(customReason);
        writeAssert('archivedReason = reason từ request (không hard-code)', true);
    });

    // =========================================================================
    // TC-007-03: UI submit modal archive
    // =========================================================================
    test('TC-007-03 UI submit archive modal thành công', async ({
        loggedInPage,
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc007-03', ownerTeamId: teams[0] }, opts);
        // Sẽ archive → không add createdIds

        await openDetailPage(loggedInPage, seeded.id);
        await openArchiveModal(loggedInPage);
        const reason = `UI archive reason ${Date.now()}`;
        await submitArchive(loggedInPage, reason);

        // Đợi backend + refresh
        await loggedInPage.waitForTimeout(1000);

        const detail = await getProcessById(request, seeded.id, opts);
        expect(detail.body?.data?.status).toBe('archived');
        expect(detail.body?.data?.archivedReason).toBe(reason);
        writeAssert('UI archive OK, reason động', true);
    });

    // =========================================================================
    // TC-007-04: Reason < 10 ký tự → 400
    // =========================================================================
    test('TC-007-04 Archive reason < 10 ký tự → 400', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc007-04', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        const status = await archiveProcess(request, seeded.id, 'short', false, opts);
        expect(status).toBe(400);
        writeAssert('Response 400 khi reason < 10 ký tự', true);
    });

    // =========================================================================
    // TC-007-05: force=true chấp nhận (khi có/không running đều nên chạy được)
    // =========================================================================
    test('TC-007-05 Archive force=true chấp nhận', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc007-05', ownerTeamId: teams[0] }, opts);
        const status = await archiveProcess(request, seeded.id, 'Force archive test 20+ chars OK', true, opts);
        expect(status).toBe(200);
        writeAssert('force=true archive OK', true);
    });

    // =========================================================================
    // TC-007-06: SKIP — case sensitive strict chỉ ràng buộc ở UI Force Archive Modal
    // =========================================================================
    test('TC-007-06 Force Archive UI check case sensitive (SKIP - cần instance running)', async () => {
        test.skip(true, 'Force Archive modal chỉ mở khi có runningCount > 0');
    });

    // =========================================================================
    // TC-007-07: SKIP tương tự
    // =========================================================================
    test('TC-007-07 Force Archive reason < 20 ký tự (SKIP)', async () => {
        test.skip(true, 'Force Archive modal chỉ mở khi có runningCount > 0');
    });

    // =========================================================================
    // TC-007-08: SKIP tương tự
    // =========================================================================
    test('TC-007-08 Force Archive thiếu confirm checkbox (SKIP)', async () => {
        test.skip(true, 'Force Archive modal chỉ mở khi có runningCount > 0');
    });

    // =========================================================================
    // TC-007-09: Soft delete — bản ghi vẫn tồn tại
    // =========================================================================
    test('TC-007-09 Archive là soft delete — GET detail vẫn trả về', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc007-09', ownerTeamId: teams[0] }, opts);
        await archiveProcess(request, seeded.id, 'soft delete verify', false, opts);

        // Detail vẫn phải trả 200 (soft delete)
        const detail = await getProcessById(request, seeded.id, opts);
        expect(detail.status).toBe(200);
        expect(detail.body?.data?.id).toBe(seeded.id);
        expect(detail.body?.data?.status).toBe('archived');
        writeAssert('Detail vẫn accessible sau archive (soft delete)', true);
    });

    // =========================================================================
    // TC-007-10: SKIP RBAC
    // =========================================================================
    test('TC-007-10 Force Archive chỉ Admin (SKIP - chỉ có Admin)', async () => {
        test.skip(true, 'Chỉ có Platform Admin');
    });

    // =========================================================================
    // TC-007-11: Archived process bị ẩn khỏi list mặc định
    // =========================================================================
    test('TC-007-11 Archived process không có trong list mặc định', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc007-11', ownerTeamId: teams[0] }, opts);
        await archiveProcess(request, seeded.id, 'archive to test list default filter', false, opts);

        writeStep('List với status=active không có process này');
        const activeList = await listProcesses(request, { status: 'active', pageSize: 200 }, opts);
        const foundInActive = activeList.body.data.some((p: any) => p.id === seeded.id);
        expect(foundInActive).toBe(false);
        writeAssert('Archived process KHÔNG có trong list status=active', true);

        writeStep('List với status=archived phải có process này');
        const archivedList = await listProcesses(request, { status: 'archived', pageSize: 200 }, opts);
        const foundInArchived = archivedList.body.data.some((p: any) => p.id === seeded.id);
        expect(foundInArchived).toBe(true);
        writeAssert('Archived process có trong list status=archived', true);
    });
});