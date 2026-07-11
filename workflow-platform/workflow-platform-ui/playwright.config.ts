import { defineConfig, devices } from '@playwright/test';

export default defineConfig({
    testDir: './tests',
    testMatch: /.*\.spec\.ts/,
    globalSetup: require.resolve('./tests/global-setup.ts'),

    // CHẠY TUẦN TỰ - tránh 2 test cùng ghi log 1 file
    workers: 1,
    fullyParallel: false,
    retries: 0,

    // Timeout mặc định cho từng test
    timeout: 60_000,
    expect: { timeout: 10_000 },

    reporter: [
        ['list'],
        ['html', { outputFolder: 'playwright-report', open: 'never' }],
        ['json', { outputFile: 'logs/playwright-report.json' }],
    ],

    use: {
        baseURL: 'http://localhost:4200',
        trace: 'retain-on-failure',
        screenshot: 'only-on-failure',
        video: 'off',
        // Header X-Environment ngầm định cho API request
        extraHTTPHeaders: {
            'X-Environment': 'dev',
        },
    },

    projects: [
        {
            name: 'ep001-chromium',
            testDir: './tests/ep001',
            use: { ...devices['Desktop Chrome'] },
        },
    ],
});