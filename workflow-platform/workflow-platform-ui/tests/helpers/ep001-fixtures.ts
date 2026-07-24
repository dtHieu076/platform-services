// tests/helpers/ep001-fixtures.ts
// -----------------------------------------------------------------------------
// Playwright fixture cho EP-001:
//   - loggedInPage : browser đã login qua UI (dùng cho UI test)
//   - adminToken   : JWT lấy qua API 1 lần cho cả worker (dùng cho API test)
//   - apiEnv       : X-Environment mặc định ("dev")
//   - correlationId: unique per test, đã inject vào page + trả về để gắn thủ công
// -----------------------------------------------------------------------------

import { test as base, expect, Page, APIRequestContext } from '@playwright/test';
import {
    writeTestStart,
    writeTestEnd,
    writeApiRequest,
    writeApiResponse,
    writeBrowserError,
} from './test-log-writer';
import { newCorrelationId } from './correlation';
import { loginAsPlatformAdmin } from './login-helper';

const BE = 'http://localhost:8080';

export interface Ep001Fixtures {
    correlationId: string;
    loggedInPage: Page;
}

export interface Ep001WorkerFixtures {
    adminToken: string;
    apiEnv: string;
}

export const test = base.extend<Ep001Fixtures, Ep001WorkerFixtures>({
    // ============ WORKER-SCOPED (1 lần cho cả suite khi workers=1) ============

    apiEnv: [
        async ({ }, use) => {
            await use('dev');
        },
        { scope: 'worker' },
    ],

    adminToken: [
        async ({ }, use) => {
            // Dùng request context riêng cho worker fixture
            const { request } = await import('@playwright/test');
            const ctx = await request.newContext();
            const res = await ctx.post(`${BE}/api/v1/auth/login`, {
                data: { email: 'admin@yourplatform.com', password: 'changeme' },
                headers: { 'Content-Type': 'application/json' },
            });
            if (!res.ok()) {
                throw new Error(`Login API thất bại: ${res.status()} ${await res.text()}`);
            }
            const body = await res.json();
            const token = body?.data?.token as string;
            if (!token) throw new Error('Response login thiếu data.token');
            await ctx.dispose();
            await use(token);
        },
        { scope: 'worker' },
    ],

    // ============ TEST-SCOPED ============

    correlationId: async ({ }, use, testInfo) => {
        const tcId = extractTcId(testInfo.title);
        const cid = newCorrelationId(tcId);
        await use(cid);
    },

    loggedInPage: async ({ page, correlationId }, use, testInfo) => {
        const tcId = extractTcId(testInfo.title);
        const usId = extractUsId(testInfo.title);

        await page.route('**/api/v1/**', async (route, request) => {
            const headers = { ...request.headers(), 'X-Correlation-ID': correlationId };
            await route.continue({ headers });
        });

        page.on('request', (req) => {
            if (req.url().includes('/api/v1/')) {
                writeApiRequest({
                    method: req.method(),
                    url: req.url(),
                    correlationId,
                    body: req.postData() ?? undefined,
                });
            }
        });

        page.on('response', async (res) => {
            if (!res.url().includes('/api/v1/')) return;
            let body = '';
            try {
                body = await res.text();
            } catch {
                body = '<cannot read>';
            }
            writeApiResponse({ url: res.url(), status: res.status(), correlationId, body });
        });

        page.on('console', (msg) => {
            if (msg.type() === 'error') writeBrowserError(`[console] ${msg.text()}`);
        });
        page.on('pageerror', (err) => {
            writeBrowserError(`[pageerror] ${err.message}\n${err.stack ?? ''}`);
        });

        writeTestStart({ tcId, usId, title: testInfo.title, correlationId });
        await loginAsPlatformAdmin(page);
        await use(page);
        writeTestEnd({
            tcId,
            status: testInfo.status ?? 'unknown',
            errorMessage: testInfo.error?.message,
        });
    },
});

export { expect };

function extractTcId(title: string): string {
    const m = title.match(/^TC-[A-Z0-9-]+/);
    return m ? m[0] : 'TC-UNKNOWN';
}

function extractUsId(title: string): string {
    const m = title.match(/TC-(E1-)?(\d+)-\d+/);
    if (!m) return 'US-UNKNOWN';
    return `US-${m[1] ?? ''}${m[2]}`;
}