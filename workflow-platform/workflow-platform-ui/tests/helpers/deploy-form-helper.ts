// tests/helpers/deploy-form-helper.ts
// -----------------------------------------------------------------------------
// Thao tác UI trên trang /process-definitions/deploy cho US-001 happy path.
// -----------------------------------------------------------------------------

import { Page, expect } from '@playwright/test';
import { writeStep } from './test-log-writer';
import fs from 'fs';
import path from 'path';
import os from 'os';

export interface DeployFormInput {
    bpmnContent: string;
    filename: string;
    processName: string;
    changeSummary?: string;
}

/**
 * Điền form deploy qua UI và bấm "Triển khai".
 * Trả về processDefinitionId trên URL sau khi redirect thành công.
 */
export async function fillDeployFormAndSubmit(
    page: Page,
    input: DeployFormInput,
): Promise<string> {
    writeStep('Đi tới /process-definitions/deploy');
    await page.goto('/process-definitions/deploy');

    // Ghi BPMN ra file tạm để set input[type="file"]
    const tmpPath = path.join(os.tmpdir(), input.filename);
    fs.writeFileSync(tmpPath, input.bpmnContent, 'utf-8');

    writeStep('Upload file BPMN');
    await page.setInputFiles('input[type="file"]', tmpPath);

    writeStep(`Điền tên quy trình: "${input.processName}"`);
    await page.locator('input[formControlName="name"]').fill(input.processName);

    writeStep('Chọn team quản lý (option đầu tiên khả dụng)');
    const teamSelect = page.locator('select').first();
    await teamSelect.selectOption({ index: 1 }); // 0 là placeholder rỗng

    if (input.changeSummary) {
        writeStep(`Điền tóm tắt thay đổi`);
        await page.locator('textarea[formControlName="changeSummary"]').fill(input.changeSummary);
    }

    writeStep('Bấm nút "Triển khai"');
    await page.getByRole('button', { name: /^Triển khai$/i }).click();

    writeStep('Đợi redirect về trang chi tiết /process-definitions/:id');
    await page.waitForURL(/\/process-definitions\/[0-9a-f-]{36}/i, { timeout: 20_000 });

    const m = page.url().match(/\/process-definitions\/([0-9a-f-]{36})/i);
    const id = m?.[1] ?? '';
    expect(id, 'Không lấy được processDefinitionId trên URL').not.toBe('');
    writeStep(`Deploy thành công, processId=${id}`);

    // Cleanup file tạm
    try {
        fs.unlinkSync(tmpPath);
    } catch {
        /* ignore */
    }
    return id;
}

// -----------------------------------------------------------------------------
// UI flow: Deploy new version từ trang chi tiết
// -----------------------------------------------------------------------------

/**
 * Vào form Deploy với query `forProcessId=<id>` (New Version Mode),
 * upload file, chọn chính sách migrate/keep_old rồi bấm submit.
 * Trả về URL sau khi redirect.
 */
export async function fillNewVersionFormAndSubmit(
    page: Page,
    args: {
        forProcessId: string;
        bpmnContent: string;
        filename: string;
        changeSummary: string;
        policy?: 'keep_old' | 'migrate';
    },
): Promise<string> {
    writeStep(`Đi tới /process-definitions/deploy?forProcessId=${args.forProcessId}`);
    await page.goto(`/process-definitions/deploy?forProcessId=${args.forProcessId}`);

    const tmpPath = path.join(os.tmpdir(), args.filename);
    fs.writeFileSync(tmpPath, args.bpmnContent, 'utf-8');

    writeStep('Upload file BPMN mới');
    await page.setInputFiles('input[type="file"]', tmpPath);

    writeStep('Đợi form load parent process (name/team disabled)');
    await page.waitForTimeout(1000);

    writeStep(`Điền tóm tắt thay đổi`);
    await page.locator('textarea[formControlName="changeSummary"]').fill(args.changeSummary);

    if (args.policy === 'migrate') {
        writeStep('Chọn radio "Migrate"');
        await page
            .locator('input[type="radio"][name="policy"]')
            .nth(1)
            .check({ force: true });
    }

    writeStep('Bấm nút "Triển khai version mới"');
    await page.getByRole('button', { name: /Triển khai version mới|Deploy new version/i }).click();

    writeStep('Đợi redirect về trang chi tiết');
    await page.waitForURL(/\/process-definitions\/[0-9a-f-]{36}/i, { timeout: 20_000 });
    const url = page.url();

    try {
        fs.unlinkSync(tmpPath);
    } catch {
        /* ignore */
    }
    return url;
}