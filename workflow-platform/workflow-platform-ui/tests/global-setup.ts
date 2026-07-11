// tests/global-setup.ts
// -----------------------------------------------------------------------------
// Playwright global setup: reset frontend-test-log.txt trước khi chạy suite.
// -----------------------------------------------------------------------------

import { resetFrontendLog, writeLog, writeBlock } from './helpers/test-log-writer';

async function globalSetup(): Promise<void> {
    resetFrontendLog();
    writeBlock('EP-001 REGRESSION SUITE - FRONTEND LOG');
    writeLog(`RUN_AT: ${new Date().toISOString()}`);
    writeLog(`BASE_URL: http://localhost:4200`);
    writeLog(`BACKEND: http://localhost:8080`);
}

export default globalSetup;