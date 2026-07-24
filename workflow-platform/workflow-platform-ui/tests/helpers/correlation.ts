// tests/helpers/correlation.ts
// -----------------------------------------------------------------------------
// Sinh Correlation-ID để nối FE log ↔ BE log.
// Format: REQ-{tcId}-{timestamp}-{short-uuid}
// -----------------------------------------------------------------------------

import crypto from 'crypto';

export function newCorrelationId(tcId: string): string {
    const ts = Date.now();
    const uuid = crypto.randomUUID().substring(0, 8);
    return `REQ-${tcId}-${ts}-${uuid}`;
}