// tests/helpers/lifecycle-modal-helper.ts
// -----------------------------------------------------------------------------
// UI helper cho các modal lifecycle: suspend / archive / force archive / unarchive.
// -----------------------------------------------------------------------------

import { Page, expect } from '@playwright/test';
import { writeStep } from './test-log-writer';

// ============ SUSPEND ============

export async function openSuspendModal(page: Page): Promise<void> {
    writeStep('Bấm nút Tạm ngưng');
    await page.getByRole('button', { name: /^Tạm ngưng$|^Suspend$/i }).click();
    await expect(page.locator('pd-suspend-modal')).toBeVisible({ timeout: 5_000 });
}

export async function submitSuspend(
    page: Page,
    input: { reason: string; suspendRunning?: boolean },
): Promise<void> {
    const modal = page.locator('pd-suspend-modal');
    writeStep(`Điền reason: "${input.reason}"`);
    await modal.locator('textarea[formControlName="reason"]').fill(input.reason);

    if (input.suspendRunning) {
        writeStep('Tick checkbox "Tạm ngưng cả instances đang chạy"');
        await modal.locator('input[formControlName="suspendRunningInstances"]').check();
    }

    writeStep('Bấm Xác nhận tạm dừng');
    await modal.getByRole('button', { name: /Xác nhận tạm dừng|Confirm suspension/i }).click();
}

// ============ ARCHIVE (thường) ============

export async function openArchiveModal(page: Page): Promise<void> {
    writeStep('Bấm nút Lưu trữ');
    await page.getByRole('button', { name: /^Lưu trữ$|^Archive$/i }).click();
    await expect(page.locator('pd-archive-modal')).toBeVisible({ timeout: 5_000 });
}

export async function submitArchive(page: Page, reason: string): Promise<void> {
    const modal = page.locator('pd-archive-modal');
    writeStep(`Điền reason: "${reason}"`);
    await modal.locator('textarea[formControlName="reason"]').fill(reason);

    writeStep('Bấm Xác nhận lưu trữ');
    await modal.getByRole('button', { name: /Xác nhận lưu trữ|Confirm archive/i }).click();
}

// ============ FORCE ARCHIVE ============

export async function openForceArchiveModal(page: Page): Promise<void> {
    writeStep('Bấm nút Lưu trữ (khi còn running → mở Force Archive)');
    await page.getByRole('button', { name: /^Lưu trữ$|^Archive$/i }).click();
    await expect(page.locator('pd-force-archive-modal')).toBeVisible({ timeout: 5_000 });
}

export async function submitForceArchive(
    page: Page,
    input: { bpmnProcessId: string; reason: string },
): Promise<void> {
    const modal = page.locator('pd-force-archive-modal');
    writeStep(`Gõ lại bpmnProcessId="${input.bpmnProcessId}"`);
    await modal.locator('input[formControlName="bpmnProcessId"]').fill(input.bpmnProcessId);

    writeStep(`Điền reason`);
    await modal.locator('textarea[formControlName="reason"]').fill(input.reason);

    writeStep('Tick checkbox confirm');
    await modal.locator('input[formControlName="confirm"]').check();

    writeStep('Bấm nút Xác nhận ép buộc');
    await modal.getByRole('button', { name: /Xác nhận ép buộc|Confirm force archive/i }).click();
}

// ============ UNARCHIVE ============

export async function openUnarchiveModal(page: Page): Promise<void> {
    writeStep('Bấm nút Khôi phục quy trình');
    await page.getByRole('button', { name: /Khôi phục quy trình|Restore process/i }).click();
    await expect(page.locator('pd-unarchive-modal')).toBeVisible({ timeout: 5_000 });
}

export async function submitUnarchive(
    page: Page,
    input: { bpmnProcessId: string; reason: string },
): Promise<void> {
    const modal = page.locator('pd-unarchive-modal');
    await modal.locator('input[formControlName="bpmnProcessId"]').fill(input.bpmnProcessId);
    await modal.locator('textarea[formControlName="reason"]').fill(input.reason);
    await modal.locator('input[formControlName="confirm"]').check();
    await modal.getByRole('button', { name: /Xác nhận khôi phục|Confirm restoration/i }).click();
}

// ============ DIFF MODAL ============

export async function openDiffModal(page: Page): Promise<void> {
    writeStep('Mở dropdown Thêm hành động');
    await page.getByRole('button', { name: /Thêm|More/i }).first().click();

    writeStep('Chọn "So sánh phiên bản"');
    await page.getByRole('button', { name: /So sánh phiên bản|Compare versions/i }).click();

    await expect(page.locator('pd-diff-modal')).toBeVisible({ timeout: 5_000 });
}

export async function submitDiff(page: Page, from: number, to: number): Promise<void> {
    const modal = page.locator('pd-diff-modal');
    writeStep(`Chọn from=v${from}, to=v${to}`);
    await modal.locator('select[formControlName="fromVersion"]').selectOption(String(from));
    await modal.locator('select[formControlName="toVersion"]').selectOption(String(to));

    writeStep('Bấm So sánh');
    await modal.getByRole('button', { name: /^So sánh$|^Compare$/i }).click();
}

// ============ OWNER MODAL ============

export async function openOwnerModal(page: Page): Promise<void> {
    writeStep('Mở dropdown Thêm hành động');
    await page.getByRole('button', { name: /Thêm|More/i }).first().click();

    writeStep('Chọn "Đổi team sở hữu"');
    await page.getByRole('button', { name: /Đổi team sở hữu|Change owner/i }).click();

    await expect(page.locator('pd-owner-modal')).toBeVisible({ timeout: 5_000 });
}

export async function submitOwner(page: Page, teamId: string): Promise<void> {
    const modal = page.locator('pd-owner-modal');
    writeStep(`Chọn ownerTeamId=${teamId}`);
    // pd-team-select là custom control có <select> bên trong
    await modal.locator('pd-team-select select').selectOption(teamId);

    writeStep('Bấm Xác nhận');
    await modal.getByRole('button', { name: /^Xác nhận$|^Confirm$/i }).click();
}

// ============ MIGRATE MODAL ============

export async function openMigrateModal(page: Page): Promise<void> {
    writeStep('Mở dropdown Thêm hành động');
    await page.getByRole('button', { name: /Thêm|More/i }).first().click();

    writeStep('Chọn "Migrate instances"');
    await page.getByRole('button', { name: /Migrate instances/i }).click();

    await expect(page.locator('pd-migrate-modal')).toBeVisible({ timeout: 5_000 });
}

export async function submitMigrate(
    page: Page,
    input: { targetVersion: number; reason: string },
): Promise<void> {
    const modal = page.locator('pd-migrate-modal');
    writeStep(`Chọn targetVersion=v${input.targetVersion}`);
    await modal.locator('select[formControlName="targetVersion"]').selectOption(String(input.targetVersion));

    writeStep(`Điền reason: "${input.reason}"`);
    await modal.locator('textarea[formControlName="reason"]').fill(input.reason);

    writeStep('Tick checkbox confirm');
    await modal.locator('input[formControlName="confirm"]').check();

    writeStep('Bấm Bắt đầu migrate');
    await modal.getByRole('button', { name: /Bắt đầu migrate|Start migration/i }).click();
}