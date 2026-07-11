// tests/helpers/test-log-writer.ts
// -----------------------------------------------------------------------------
// Ghi frontend-test-log.txt theo cùng format với backend-test-log.txt.
// Mọi test EP-001 dùng writer này để AI đọc log được đồng bộ.
// -----------------------------------------------------------------------------

import fs from 'fs';
import path from 'path';

const LOG_DIR = path.resolve(__dirname, '../../logs');
const FE_LOG_FILE = path.join(LOG_DIR, 'frontend-test-log.txt');

function ensureLogDir(): void {
    if (!fs.existsSync(LOG_DIR)) {
        fs.mkdirSync(LOG_DIR, { recursive: true });
    }
}

/** Xoá log cũ - gọi 1 lần đầu run. */
export function resetFrontendLog(): void {
    ensureLogDir();
    fs.writeFileSync(FE_LOG_FILE, '', 'utf-8');
}

/** Ghi 1 dòng vào frontend-test-log.txt. */
export function writeLog(msg: string): void {
    ensureLogDir();
    const ts = new Date().toISOString();
    fs.appendFileSync(FE_LOG_FILE, `${ts} ${msg}\n`, 'utf-8');
}

/** Ghi header block phân cách. */
export function writeBlock(title: string): void {
    writeLog('');
    writeLog('='.repeat(80));
    writeLog(title);
    writeLog('='.repeat(80));
}

/** Ghi thông tin bắt đầu test. */
export function writeTestStart(opts: {
    tcId: string;
    usId: string;
    title: string;
    correlationId: string;
}): void {
    writeBlock(`TEST_START ${opts.tcId}`);
    writeLog(`US_ID: ${opts.usId}`);
    writeLog(`TC_ID: ${opts.tcId}`);
    writeLog(`TITLE: ${opts.title}`);
    writeLog(`CORRELATION_ID: ${opts.correlationId}`);
}

/** Ghi thông tin kết thúc test. */
export function writeTestEnd(opts: {
    tcId: string;
    status: string;
    errorMessage?: string;
}): void {
    writeLog(`TEST_STATUS: ${opts.status}`);
    if (opts.errorMessage) {
        writeLog(`ERROR_MESSAGE: ${opts.errorMessage}`);
    }
    writeBlock(`TEST_END ${opts.tcId}`);
}

/** Ghi bước UI. */
export function writeStep(msg: string): void {
    writeLog(`[STEP] ${msg}`);
}

/** Ghi assertion. */
export function writeAssert(msg: string, pass: boolean): void {
    writeLog(`[ASSERT ${pass ? 'PASS' : 'FAIL'}] ${msg}`);
}

/** Ghi API request (từ page.on('request')). */
export function writeApiRequest(opts: {
    method: string;
    url: string;
    correlationId?: string;
    body?: string;
}): void {
    writeLog(`[API_REQ] ${opts.method} ${opts.url}`);
    if (opts.correlationId) writeLog(`  X-Correlation-ID: ${opts.correlationId}`);
    if (opts.body) writeLog(`  BODY: ${truncate(opts.body, 2000)}`);
}

/** Ghi API response (từ page.on('response')). */
export function writeApiResponse(opts: {
    url: string;
    status: number;
    correlationId?: string;
    body?: string;
}): void {
    writeLog(`[API_RES] ${opts.url} → ${opts.status}`);
    if (opts.correlationId) writeLog(`  X-Correlation-ID: ${opts.correlationId}`);
    if (opts.body) writeLog(`  BODY: ${truncate(opts.body, 2000)}`);
}

/** Ghi lỗi runtime FE. */
export function writeBrowserError(msg: string): void {
    writeLog(`[BROWSER_ERR] ${msg}`);
}

function truncate(s: string, n: number): string {
    return s.length <= n ? s : s.substring(0, n) + `... [truncated ${s.length - n} chars]`;
}