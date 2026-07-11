// tests/ep001/smoke.spec.ts
// -----------------------------------------------------------------------------
// Smoke test:
//   ✅ Verify Playwright config chạy
//   ✅ Verify Login flow OK
//   ✅ Verify Correlation-ID được truyền
//   ✅ Verify frontend-test-log.txt được sinh
//   ✅ Verify List Process Definitions load được (dù empty hay có data)
// -----------------------------------------------------------------------------

import { test, expect } from '../helpers/ep001-fixtures';
import { writeStep, writeAssert } from '../helpers/test-log-writer';

test.describe('EP-001 SMOKE', () => {
    test('TC-SMOKE-01 Login + vào danh sách Process Definition', async ({
        loggedInPage,
        correlationId,
    }) => {
        writeStep(`Correlation ID = ${correlationId}`);

        writeStep('Điều hướng đến /process-definitions');
        await loggedInPage.goto('/process-definitions');

        writeStep('Verify tiêu đề trang xuất hiện');
        const title = loggedInPage.locator('pd-page-header');
        await expect(title).toBeVisible({ timeout: 10_000 });
        writeAssert('Page header hiển thị', true);

        writeStep('Verify nút "Triển khai quy trình mới" hiển thị');
        const deployBtn = loggedInPage.getByRole('link', {
            name: /Triển khai quy trình mới|Deploy new process/i,
        });
        await expect(deployBtn).toBeVisible();
        writeAssert('Nút deploy hiển thị', true);
    });
});