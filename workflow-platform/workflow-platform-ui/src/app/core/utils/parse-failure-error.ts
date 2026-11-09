/**
 * Parser bóc tách error message thô từ backend thành cấu trúc có thể hiển thị.
 *
 * Backend có thể trả về `normalizedMessage` dạng:
 *   "VariableTypeException: Cannot convert @Variable 'amount' to BigDecimal on job 2251799813716820 --- com.workflowplatform.sdk.api.exception.VariableTypeException: Cannot convert @Variable 'amount' to Bi…"
 *
 * Mục tiêu: trích ra (exceptionClass, messageBody, jobKey, rawClass) để UI hiển thị gọn.
 */
export interface ParsedFailureError {
  readonly exceptionClass: string | null;
  readonly message: string;
  readonly jobKey: string | null;
  readonly rawClass: string | null;
}

const EMPTY_ERROR: ParsedFailureError = {
  exceptionClass: null,
  message: 'Không có mô tả lỗi',
  jobKey: null,
  rawClass: null,
};

/**
 * Parse lỗi. Trả về `null` nếu input null/blank để caller tự quyết định fallback.
 */
export function parseFailureError(rawMessage: string | null | undefined): ParsedFailureError {
  if (!rawMessage || rawMessage.trim().length === 0) {
    return EMPTY_ERROR;
  }

  // 1) Tách phần đầu và phần sau " --- " (backend concat rawClass)
  const parts = rawMessage.split(/\s*---\s*/);
  const primary = (parts[0] ?? '').trim();
  const secondary = (parts[1] ?? '').trim();

  // 2) Bóc exceptionClass nếu có prefix dạng "XxxException: " hoặc "com.foo.XxxException: "
  let exceptionClass: string | null = null;
  let body = primary;

  // Match cả FQN (com.workflow...VariableTypeException) và short name (VariableTypeException)
  const classMatch = primary.match(/^([A-Za-z_][\w.$]*Exception)\s*:\s*([\s\S]*)$/);
  if (classMatch) {
    exceptionClass = classMatch[1];
    body = classMatch[2].trim();
  }

  // 3) Bóc job key ở cuối message: "on job 2251799813716820"
  let jobKey: string | null = null;
  const jobMatch = body.match(/\s+on\s+job\s+(\d+)\s*$/i);
  if (jobMatch) {
    jobKey = jobMatch[1];
    body = body.replace(/\s+on\s+job\s+\d+\s*$/i, '').trim();
  }

  // 4) Bóc rawClass từ phần secondary ("com.foo.XxxException: ...")
  let rawClass: string | null = null;
  if (secondary) {
    const rawMatch = secondary.match(/^([a-z][\w.$]*Exception)/);
    if (rawMatch) rawClass = rawMatch[1];
  }

  // 5) Nếu message rỗng sau khi bóc → fallback về raw primary (không cắt cụt)
  if (!body) body = primary;

  // 6) Nếu message vẫn quá dài → cắt ở ranh giới TỪ, không cắt giữa từ
  const MAX_LEN = 180;
  if (body.length > MAX_LEN) {
    const cutoff = body.lastIndexOf(' ', MAX_LEN);
    body = (cutoff > MAX_LEN * 0.6 ? body.slice(0, cutoff) : body.slice(0, MAX_LEN)) + '…';
  }

  return {
    exceptionClass,
    message: body,
    jobKey,
    rawClass,
  };
}

/** Lấy tên class ngắn gọn từ FQN (com.foo.BarException -> BarException) */
export function shortClassName(fqn: string | null): string | null {
  if (!fqn) return null;
  const parts = fqn.split('.');
  return parts[parts.length - 1] || fqn;
}
