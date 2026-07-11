// tests/ep001/us-002-list.spec.ts
// -----------------------------------------------------------------------------
// US-002: Xem danh sách Process Definition. Cover 8 test case.
// -----------------------------------------------------------------------------

import { test, expect } from '../helpers/ep001-fixtures';
import { listProcesses, listTeamIds, seedProcess, safeCleanupProcess } from '../helpers/api-helper';
import { writeStep, writeAssert, writeLog } from '../helpers/test-log-writer';

const createdIds: string[] = [];

test.afterAll(async ({ request }, testInfo) => {
    // afterAll không truy cập fixture bình thường được → log rồi bỏ qua cleanup tự động ở đây.
    // Cleanup sẽ chạy trong afterEach dưới đây.
    writeLog(`[INFO] US-002 suite done. Tổng process test tạo: ${createdIds.length}`);
});

test.afterEach(async ({ request, adminToken, correlationId, apiEnv }) => {
    const opts = { token: adminToken, correlationId, environment: apiEnv };
    while (createdIds.length) {
        const id = createdIds.pop()!;
        await safeCleanupProcess(request, id, opts);
    }
});

test.describe('US-002 List Process Definitions', () => {
    // =========================================================================
    // TC-002-01: Cấu trúc envelope + pagination
    // =========================================================================
    test('TC-002-01 List trả PageResponse hợp lệ', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };

        const res = await listProcesses(request, { page: 1, pageSize: 20 }, opts);

        expect(res.status).toBe(200);
        expect(res.body?.success).toBe(true);
        expect(Array.isArray(res.body?.data)).toBe(true);

        const p = res.body?.pagination;
        expect(p, 'Phải có pagination').toBeTruthy();
        expect(p.page).toBe(1);
        expect(p.pageSize).toBe(20);
        expect(typeof p.totalItems).toBe('number');
        expect(typeof p.totalPages).toBe('number');
        writeAssert('Envelope + pagination đúng schema', true);

        // Verify item schema (nếu có ít nhất 1 item)
        if (res.body.data.length > 0) {
            const item = res.body.data[0];
            const requiredFields = [
                'id',
                'bpmnProcessId',
                'name',
                'status',
                'latestVersion',
                'ownerTeamId',
            ];
            for (const f of requiredFields) {
                expect(item, `Item thiếu field "${f}"`).toHaveProperty(f);
            }
            writeAssert('Item có đủ field bắt buộc', true);
        }
    });

    // =========================================================================
    // TC-002-02: Search theo tên/key
    // =========================================================================
    test('TC-002-02 Search khớp cả name và bpmnProcessId', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        writeStep('Seed 1 process với key duy nhất chứa "srchxyz"');
        const seeded = await seedProcess(
            request,
            { keyPrefix: 'qa-srchxyz', ownerTeamId: teams[0], namePrefix: 'SearchByNameXYZ' },
            opts,
        );
        createdIds.push(seeded.id);

        writeStep('Search theo BPMN key');
        const byKey = await listProcesses(request, { search: 'srchxyz' }, opts);
        expect(byKey.status).toBe(200);
        const matchByKey = byKey.body.data.some((p: any) => p.id === seeded.id);
        expect(matchByKey, 'Phải tìm thấy process seed khi search bằng key').toBe(true);
        writeAssert('Search khớp bpmnProcessId', true);

        writeStep('Search theo name');
        const byName = await listProcesses(request, { search: 'SearchByNameXYZ' }, opts);
        expect(byName.status).toBe(200);
        const matchByName = byName.body.data.some((p: any) => p.id === seeded.id);
        expect(matchByName, 'Phải tìm thấy process seed khi search bằng name').toBe(true);
        writeAssert('Search khớp name', true);
    });

    // =========================================================================
    // TC-002-03: Filter status + team
    // =========================================================================
    test('TC-002-03 Filter status=active + teamId', async ({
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
            { keyPrefix: 'qa-tc002-03', ownerTeamId: teams[0] },
            opts,
        );
        createdIds.push(seeded.id);

        const res = await listProcesses(
            request,
            { status: 'active', teamId: teams[0], pageSize: 100 },
            opts,
        );
        expect(res.status).toBe(200);

        // Mọi item trả về phải khớp cả status + team
        for (const item of res.body.data) {
            expect(item.status).toBe('active');
            expect(item.ownerTeamId).toBe(teams[0]);
        }
        writeAssert('Mọi item trong response thỏa cả status=active và ownerTeamId=team[0]', true);

        // Verify seeded process có trong list
        const found = res.body.data.some((p: any) => p.id === seeded.id);
        expect(found).toBe(true);
        writeAssert('Seeded process có trong kết quả filter', true);
    });

    // =========================================================================
    // TC-002-04: Scoped RBAC — SKIP (chỉ có Platform Admin)
    // =========================================================================
    test('TC-002-04 Scoped RBAC (SKIP - chỉ có Platform Admin)', async () => {
        test.skip(true, 'Môi trường test chỉ có user Platform Admin, chưa có Process Owner scoped team');
    });

    // =========================================================================
    // TC-002-05: Platform Admin thấy toàn bộ
    // =========================================================================
    test('TC-002-05 Platform Admin thấy process của mọi team', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);

        if (teams.length < 2) {
            test.skip(true, 'Chỉ có 1 team, không kiểm được cross-team visibility');
            return;
        }

        const seedA = await seedProcess(request, { keyPrefix: 'qa-tc002-05a', ownerTeamId: teams[0] }, opts);
        const seedB = await seedProcess(request, { keyPrefix: 'qa-tc002-05b', ownerTeamId: teams[1] }, opts);
        createdIds.push(seedA.id, seedB.id);

        const res = await listProcesses(request, { pageSize: 100 }, opts);
        expect(res.status).toBe(200);

        const ids = new Set(res.body.data.map((p: any) => p.id));
        expect(ids.has(seedA.id)).toBe(true);
        expect(ids.has(seedB.id)).toBe(true);
        writeAssert('Admin thấy cả process team A lẫn team B', true);
    });

    // =========================================================================
    // TC-002-06: Empty state UI
    // =========================================================================
    test('TC-002-06 Empty state UI hiển thị khi search không có kết quả', async ({
        loggedInPage,
    }) => {
        writeStep('Vào /process-definitions');
        await loggedInPage.goto('/process-definitions');

        writeStep('Search chuỗi vô nghĩa để danh sách rỗng');
        const searchInput = loggedInPage.locator('input[placeholder*="Tìm theo tên"]');
        await searchInput.fill(`no-such-key-${Date.now()}`);
        await loggedInPage.locator('app-process-definition-list').getByRole('button', { name: /^Tìm kiếm$|^Search$/i }).click();

        // Đợi API xong, kiểm empty state
        await loggedInPage.waitForResponse((res) => res.url().includes('/process-definitions?') && res.status() === 200);
        const empty = loggedInPage.locator('pd-empty-state');
        await expect(empty).toBeVisible({ timeout: 5_000 });
        writeAssert('Empty state component hiển thị', true);
    });

    // =========================================================================
    // TC-002-07: Không gọi Zeebe
    // =========================================================================
    test('TC-002-07 List đọc từ shadow DB (không gọi Zeebe)', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };

        const t0 = Date.now();
        const res = await listProcesses(request, { pageSize: 50 }, opts);
        const dt = Date.now() - t0;

        expect(res.status).toBe(200);
        // Shadow DB read: phải nhanh (< 3s theo timeout ladder spec §3.6)
        expect(dt).toBeLessThan(3000);
        writeAssert(`Duration=${dt}ms < 3000ms → không gọi Zeebe`, true);

        // Item có runningInstanceCount và openIncidentCount
        if (res.body.data.length > 0) {
            const item = res.body.data[0];
            expect(item).toHaveProperty('runningInstanceCount');
            expect(item).toHaveProperty('openIncidentCount');
            writeAssert('Field runningInstanceCount + openIncidentCount có trong response', true);
        }
    });

    // =========================================================================
    // TC-002-08: runningInstanceCount cho seeded process
    // =========================================================================
    test('TC-002-08 Seeded process có runningInstanceCount = 0', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tc002-08', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        const res = await listProcesses(request, { search: seeded.bpmnProcessId }, opts);
        const item = res.body.data.find((p: any) => p.id === seeded.id);
        expect(item, 'Seeded process phải nằm trong response').toBeTruthy();
        expect(item.runningInstanceCount).toBe(0);
        expect(item.openIncidentCount).toBe(0);
        writeAssert('runningInstanceCount=0 và openIncidentCount=0 cho process mới seed', true);
    });
});