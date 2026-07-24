package com.workflowplatform.sdk.transport;

import com.fasterxml.jackson.databind.JsonNode;

import com.workflowplatform.sdk.api.exception.PlatformAuthException;
import com.workflowplatform.sdk.api.exception.PlatformException;
import com.workflowplatform.sdk.transport.serialization.JsonMapper;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Package-private helper that turns a raw {@link HttpResponse} into
 * either a typed response object or the appropriate SDK exception.
 *
 * <p>
 * Every Platform endpoint answers with the envelope described in the
 * API spec section 1.3:
 * 
 * <pre>
 *   {
 *     "success": true|false,
 *     "data":    { ... }  // present on success
 *     "error":   { "code": "...", "message": "...", "details": [] }
 *     "meta":    { "requestId": "...", "timestamp": "..." }
 *   }
 * </pre>
 *
 * <p>
 * Behavior:
 * <ul>
 * <li>on {@code success = true}, unwraps {@code data} and deserializes
 * it into the caller-supplied target type;</li>
 * <li>on {@code success = false} <b>or</b> on any HTTP 4xx/5xx status,
 * throws the SDK exception whose semantics match the response —
 * {@link PlatformAuthException} for 401/403 (which are never
 * retried), {@link PlatformException} otherwise (with
 * {@code isRetryable} available on the exception's HTTP status
 * and error code).</li>
 * </ul>
 *
 * <p>
 * The set of HTTP status codes considered retryable is exposed
 * as {@link #RETRYABLE_HTTP_STATUS_CODES} so the retry executor can
 * consult it without re-parsing the response.
 */
final class HttpResponseParser {

    /**
     * HTTP status codes for which a network-transient interpretation is
     * safe (server unavailable / server overloaded). The executor
     * combines this with the RetryPolicy's error-code set to decide
     * whether to retry.
     */
    static final Set<Integer> RETRYABLE_HTTP_STATUS_CODES = Set.of(429, 500, 502, 503, 504);

    /**
     * Backend error codes that always map to {@link PlatformAuthException}
     * regardless of the HTTP status (defensive — the backend already
     * returns 401/403 for these, but we double-check by code to survive
     * any future backend refactor).
     */
    private static final Set<String> AUTH_ERROR_CODES = Set.of(
            "INVALID_API_KEY",
            "CREDENTIAL_EXPIRED",
            "UNAUTHENTICATED",
            "SERVICE_NOT_AUTHORIZED",
            "ACCESS_DENIED");

    private HttpResponseParser() {
    }

    /**
     * Parses the response and returns the {@code data} payload as the
     * requested type, or throws the appropriate SDK exception.
     *
     * @param response the raw HTTP response; never null
     * @param dataType the type to unwrap {@code data} into; use
     *                 {@code Void.class} for endpoints with no response body
     * @param <T>      the response type
     * @return the deserialized payload
     * @throws PlatformAuthException on 401/403 or an auth-flavored error code
     * @throws PlatformException     on any other error response
     */
   static <T> T parse(HttpResponse<String> response, Class<T> dataType) {
        int status = response.statusCode();
        String body = response.body();

        // Hoàn thiện xử lý cho trường hợp yêu cầu kiểu String và dữ liệu trả về là XML/Text thô
        if (dataType == String.class && body != null) {
            String trimmed = body.trim();
            if (trimmed.startsWith("<") || !trimmed.startsWith("{")) {
                if (status >= 400) {
                    throw new PlatformException(status, "ERROR_RESPONSE", body, List.of());
                }
                return dataType.cast(body);
            }
        }

        // Try to parse the envelope. An unparseable body on an error
        // status still becomes a PlatformException with a synthetic code
        // so callers get a well-typed exception either way.
        JsonNode root;
        try {
            root = JsonMapper.readTree(body == null ? "{}" : body);
        } catch (RuntimeException ex) {
            if (status >= 400) {
                throw new PlatformException(status, "MALFORMED_RESPONSE",
                        "Server returned HTTP " + status + " with an unparseable body",
                        List.of());
            }
            throw ex;
        }

        boolean success = root.path("success").asBoolean(status < 300);

        if (success) {
            // 2xx + success=true → unwrap data
            if (dataType == Void.class) {
                return null;
            }
            JsonNode data = root.path("data");
            return JsonMapper.treeToValue(data, dataType);
        }

        // Failure path — reconstruct the error and dispatch.
        JsonNode error = root.path("error");
        String code = error.path("code").asText("UNKNOWN_ERROR");
        String message = error.path("message").asText(
                "Request failed with HTTP " + status);

        List<Object> details = new ArrayList<>();
        if (error.has("details") && error.get("details").isArray()) {
            error.get("details").forEach(node -> details.add(
                    JsonMapper.treeToValue(node, Object.class)));
        }

        if (AUTH_ERROR_CODES.contains(code) || status == 401 || status == 403) {
            throw new PlatformAuthException(status, code, message);
        }

        throw new PlatformException(status, code, message, details);
    }
    
    /**
     * Returns true when a {@link PlatformException} is safe to retry
     * based on its HTTP status or its backend error code being present
     * in the given retryable-code set. Used by the retry executor.
     */
    static boolean isRetryable(PlatformException ex, Set<String> retryableErrorCodes) {
        if (ex instanceof PlatformAuthException) {
            return false;
        }
        int status = ex.getHttpStatus();
        if (status == -1) {
            // Transport-level error (network I/O) — always retryable.
            return true;
        }
        if (RETRYABLE_HTTP_STATUS_CODES.contains(status)) {
            return true;
        }
        return retryableErrorCodes.contains(ex.getErrorCode());
    }
}