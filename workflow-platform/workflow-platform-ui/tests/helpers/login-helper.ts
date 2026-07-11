// tests/helpers/login-helper.ts
// -----------------------------------------------------------------------------
// Đăng nhập Platform Admin (mặc định) qua UI /login.
// Sau khi thành công điều hướng về /dashboard.
// -----------------------------------------------------------------------------

import { Page, expect } from '@playwright/test';
import { writeStep } from './test-log-writer';

const ADMIN_CREDENTIALS = {
    email: process.env.PLATFORM_ADMIN_EMAIL ?? 'admin@yourplatform.com',
    password: process.env.PLATFORM_ADMIN_PASSWORD ?? 'changeme',
};

export async function loginAsPlatformAdmin(page: Page): Promise<void> {
    writeStep('Đi tới trang /login');
    await page.goto('/login');

    writeStep(`Nhập thông tin đăng nhập (${ADMIN_CREDENTIALS.email})`);
    await page.locator('input[formControlName="email"]').fill(ADMIN_CREDENTIALS.email);
    await page.locator('input[formControlName="password"]').fill(ADMIN_CREDENTIALS.password);

    writeStep('Bấm nút Đăng nhập');
    await page.locator('button[type="submit"]').click();

    writeStep('Đợi redirect về /dashboard');
    await page.waitForURL('**/dashboard', { timeout: 15_000 });
    await expect(page).toHaveURL(/\/dashboard/);
    writeStep('Đăng nhập Platform Admin thành công');
}