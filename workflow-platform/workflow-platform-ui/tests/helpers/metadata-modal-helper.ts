// tests/helpers/metadata-modal-helper.ts
// -----------------------------------------------------------------------------
// UI helper cho modal "Sửa metadata" ở trang chi tiết.
// Code FE thực tế dùng input CSV (không phải chip grid như spec v1.6 mô tả).
// -----------------------------------------------------------------------------

import { Page, expect } from '@playwright/test';
import { writeStep } from './test-log-writer';

export async function openMetadataModal(page: Page): Promise<void> {
    writeStep('Mở dropdown "Thêm hành động"');
    await page.getByRole('button', { name: /Thêm|More/i }).first().click();

    writeStep('Chọn "Sửa metadata"');
    await page.getByRole('button', { name: /Sửa metadata|Edit metadata/i }).click();

    await expect(page.locator('pd-metadata-modal')).toBeVisible({ timeout: 5_000 });
}

export async function fillMetadata(
    page: Page,
    input: { description?: string; tagsCsv?: string },
): Promise<void> {
    if (input.description !== undefined) {
        writeStep(`Điền mô tả: "${input.description}"`);
        const desc = page.locator('pd-metadata-modal textarea[formControlName="description"]');
        await desc.fill(input.description);
    }
    if (input.tagsCsv !== undefined) {
        writeStep(`Điền tags CSV: "${input.tagsCsv}"`);
        const tagsInput = page.locator('pd-metadata-modal input[formControlName="tags"]');
        await tagsInput.fill(input.tagsCsv);
    }
}

export async function submitMetadata(page: Page): Promise<void> {
    writeStep('Bấm nút Lưu');
    await page
        .locator('pd-metadata-modal')
        .getByRole('button', { name: /^Lưu$|^Save$/i })
        .click();

    // Đợi modal đóng (actionSuccess close hoặc user click X)
    await expect(page.locator('pd-metadata-modal')).toBeHidden({ timeout: 5_000 });
}