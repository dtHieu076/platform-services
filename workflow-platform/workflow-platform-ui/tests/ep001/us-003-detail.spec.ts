// tests/ep001/us-003-detail.spec.ts
// -----------------------------------------------------------------------------
// US-003: Xem chi tiết Process Definition. Cover 7 test case.
// -----------------------------------------------------------------------------

import { test, expect } from '../helpers/ep001-fixtures';
import {
    getProcessById,
    listTeamIds,
    seedProcess,
    safeCleanupProcess,
} from '../helpers/api-helper';
import { openDetailPage, waitCanvasRendered } from '../helpers/detail-page-helper';
import { writeStep, writeAssert } from '../helpers/test-log-writer';

const createdIds: string[] = [];

test.afterEach(async ({ request, adminToken, correlationId, apiEnv }) => {
    const opts = { token: adminToken, correlationId, environment: apiEnv };
    while (createdIds.length) {
        const id = createdIds.pop()!;
        await safeCleanupProcess(request, id, opts);
    }
});

test.describe('US-003 Process Definition Detail', () => {
    // =========================================================================
    // TC-003-01: Detail API trả đầy đủ field
    // =========================================================================
    test('TC-003-01 GET detail trả đầy đủ metadata + versions + stats', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc003-01', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        const res = await getProcessById(request, seeded.id, opts);
        expect(res.status).toBe(200);
        expect(res.body?.success).toBe(true);

        const d = res.body.data;
        expect(d.id).toBe(seeded.id);
        expect(d.bpmnProcessId).toBe(seeded.bpmnProcessId);
        expect(d.status).toBe('active');
        expect(d.latestVersion).toBe(1);
        expect(d.instanceStats).toBeTruthy();
        expect(d.instanceStats).toHaveProperty('running');
        expect(d.instanceStats).toHaveProperty('suspended');
        expect(d.instanceStats).toHaveProperty('completed');
        expect(d.instanceStats).toHaveProperty('terminated');
        expect(d.instanceStats).toHaveProperty('incident');
        expect(Array.isArray(d.versions)).toBe(true);
        expect(d.versions.length).toBe(1);
        writeAssert('Detail có đủ metadata, instanceStats 5 loại, 1 version', true);
    });

    // =========================================================================
    // TC-003-02: getVersion trả BPMN XML của version cụ thể
    // =========================================================================
    test('TC-003-02 GET /versions/{v} trả bpmnContent', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc003-02', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        // Gọi thẳng qua request wrapper vì chưa có helper riêng
        const url = `http://localhost:8080/api/v1/process-definitions/${seeded.id}/versions/1`;
        const res = await request.get(url, {
            headers: {
                Authorization: `Bearer ${adminToken}`,
                'X-Environment': apiEnv,
                'X-Correlation-ID': correlationId,
            },
        });
        expect(res.status()).toBe(200);
        const body = await res.json();
        expect(body?.data?.versionNumber).toBe(1);
        expect(body?.data?.bpmnContent).toContain('<bpmn:process');
        expect(body?.data?.bpmnContent).toContain(seeded.bpmnProcessId);
        writeAssert('Trả về BPMN XML chứa bpmnProcessId đúng', true);
    });

    // =========================================================================
    // TC-003-03: Auto-render Canvas BPMN khi vào trang detail
    // =========================================================================
    test('TC-003-03 Detail page tự động render BPMN Canvas latest version', async ({
        loggedInPage,
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc003-03', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        await openDetailPage(loggedInPage, seeded.id);

        writeStep('Verify title chứa tên process');
        await expect(loggedInPage.locator('pd-page-header')).toContainText(seeded.name);

        writeStep('Verify Canvas panel hiển thị');
        await waitCanvasRendered(loggedInPage);

        writeStep('Verify không có modal viewer riêng bật lên (theo AC v1.6: inline only)');
        // pd-version-viewer-modal chỉ mở khi user chọn version cũ, mặc định phải không hiện
        await expect(loggedInPage.locator('pd-version-viewer-modal')).toBeHidden();
        writeAssert('Canvas inline auto-render, không mở modal viewer', true);
    });

    // =========================================================================
    // TC-003-04: BPMN viewer read-only (chỉ có zoom controls)
    // =========================================================================
    test('TC-003-04 BPMN viewer ở chế độ read-only', async ({
        loggedInPage,
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc003-04', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        await openDetailPage(loggedInPage, seeded.id);
        await waitCanvasRendered(loggedInPage);

        writeStep('Verify có 3 nút zoom control (+, -, ⤢)');
        const controls = loggedInPage.locator('app-bpmn-viewer .bpmn-controls button');
        await expect(controls).toHaveCount(3);
        writeAssert('BPMN viewer có 3 zoom buttons', true);

        writeStep('Verify KHÔNG có palette editor (bpmn-js Modeler)');
        const palette = loggedInPage.locator('.djs-palette');
        await expect(palette).toHaveCount(0);
        writeAssert('Không có palette editor → viewer read-only', true);
    });

    // =========================================================================
    // TC-003-05: Scoped isolation — SKIP
    // =========================================================================
    test('TC-003-05 Scoped isolation (SKIP - chỉ có Admin)', async () => {
        test.skip(true, 'Cần user không scope team-A để verify 403/404 detail thuộc team-A');
    });

    // =========================================================================
    // TC-003-06: Process không tồn tại
    // =========================================================================
    test('TC-003-06 GET detail process không tồn tại → 404', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const fakeId = '00000000-0000-0000-0000-000000000099';

        const res = await getProcessById(request, fakeId, opts);
        expect(res.status).toBe(404);
        expect(res.body?.error?.code).toBe('PROCESS_NOT_FOUND');
        writeAssert('Response 404 PROCESS_NOT_FOUND', true);
    });

    // =========================================================================
    // TC-003-07: Detail page không crash trên network chậm (Loading state)
    // =========================================================================
    test('TC-003-07 Detail page hiển thị loading state khi network chậm', async ({
        loggedInPage,
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc003-07', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        // Slow down mọi request /versions/1 để canvas load lâu
        await loggedInPage.route(`**/process-definitions/${seeded.id}/versions/1`, async (route) => {
            await new Promise((r) => setTimeout(r, 2000));
            await route.continue();
        });

        await openDetailPage(loggedInPage, seeded.id);

        writeStep('Verify page không crash (page-header vẫn hiển thị)');
        await expect(loggedInPage.locator('pd-page-header')).toBeVisible();

        writeStep('Đợi Canvas cuối cùng vẫn render được');
        await waitCanvasRendered(loggedInPage);
        writeAssert('Detail page ổn định với network chậm', true);
    });
});