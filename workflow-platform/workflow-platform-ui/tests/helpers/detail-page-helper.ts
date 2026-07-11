// tests/helpers/detail-page-helper.ts
// -----------------------------------------------------------------------------
// UI helper cho trang chi tiết Process Definition.
// -----------------------------------------------------------------------------

import { Page, expect } from '@playwright/test';
import { writeStep } from './test-log-writer';

/** Mở trang chi tiết /process-definitions/:id và đợi header hiển thị. */
export async function openDetailPage(page: Page, id: string): Promise<void> {
    writeStep(`Điều hướng đến /process-definitions/${id}`);
    await page.goto(`/process-definitions/${id}`);
    await expect(page.locator('pd-page-header')).toBeVisible({ timeout: 10_000 });
}

/** Đợi Canvas BPMN render xong (auto-load latest version). */
export async function waitCanvasRendered(page: Page): Promise<void> {
    writeStep('Đợi Canvas BPMN xuất hiện');
    await expect(page.locator('.pd-detail__canvas-panel')).toBeVisible({ timeout: 15_000 });

    // pd-bpmn-viewer-panel bên trong có app-bpmn-viewer sau khi @defer trigger
    const viewer = page.locator('.pd-detail__canvas-panel app-bpmn-viewer');
    // Có thể mất chút thời gian vì @defer + fetch XML
    await expect(viewer).toBeVisible({ timeout: 15_000 });
}