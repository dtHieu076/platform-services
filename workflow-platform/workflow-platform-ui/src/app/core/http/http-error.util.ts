import { HttpErrorResponse } from '@angular/common/http';

export interface ApplicationError {
  code: string;
  message: string;
  status?: number;
  details?: unknown[];
}

export function isApplicationError(value: unknown): value is ApplicationError {
  if (!value || typeof value !== 'object') return false;

  const candidate = value as Partial<ApplicationError>;
  return typeof candidate.code === 'string' && typeof candidate.message === 'string';
}

export function normalizeApiError(error: unknown): ApplicationError {
  if (isApplicationError(error)) return error;

  if (error instanceof HttpErrorResponse) {
    const envelope: unknown = error.error;

    if (envelope && typeof envelope === 'object' && 'error' in envelope) {
      const inner = (envelope as { error?: unknown }).error;
      if (inner && typeof inner === 'object') {
        const detail = inner as {
          code?: unknown;
          message?: unknown;
          details?: unknown[];
        };
        if (typeof detail.code === 'string' || typeof detail.message === 'string') {
          return {
            code: typeof detail.code === 'string' ? detail.code : `HTTP_${error.status}`,
            message: typeof detail.message === 'string' ? detail.message : error.message || 'Lỗi không xác định',
            status: error.status,
            details: detail.details,
          };
        }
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

export function extractAgentReviewId(error: unknown): string | null {
  if (!(error instanceof HttpErrorResponse)) return null;
  const body = error.error;
  if (!body || typeof body !== 'object') return null;
  const raw = (body as { agentReviewId?: unknown }).agentReviewId;
  return typeof raw === 'string' && raw.length > 0 ? raw : null;
}
