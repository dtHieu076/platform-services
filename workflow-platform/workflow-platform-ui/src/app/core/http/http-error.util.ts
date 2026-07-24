// app/core/http/http-error.util.ts
import { HttpErrorResponse } from '@angular/common/http';

export interface NormalizedApiError {
    code: string;
    message: string;
    /** HTTP status nếu có (dùng để phân biệt 4xx vs 5xx trong reducer). */
    status?: number;
}

/**
 * Chuẩn hoá lỗi HTTP thành shape ổn định, chấp nhận:
 *   - HttpErrorResponse với envelope { success, error: { code, message } }
 *   - HttpErrorResponse với error là string
 *   - Error thông thường
 *   - Bất kỳ giá trị nào khác
 */
export function normalizeApiError(error: unknown): NormalizedApiError {
    if (error instanceof HttpErrorResponse) {
        const envelope = error.error;

        if (envelope && typeof envelope === 'object' && 'error' in envelope) {
            const inner = (envelope as { error: { code?: string; message?: string } }).error;
            if (inner?.code || inner?.message) {
                return {
                    code: inner.code ?? `HTTP_${error.status}`,
                    message: inner.message ?? error.message ?? 'Lỗi không xác định',
                    status: error.status,
                };
            }
        }

        if (typeof envelope === 'string') {
            return {
                code: `HTTP_${error.status}`,
                message: envelope || error.message,
                status: error.status,
            };
        }

        return {
            code: `HTTP_${error.status}`,
            message: error.statusText || error.message || 'Lỗi mạng',
            status: error.status,
        };
    }

    if (error instanceof Error) {
        return { code: 'CLIENT_ERROR', message: error.message };
    }

    return { code: 'UNKNOWN', message: String(error) };
}