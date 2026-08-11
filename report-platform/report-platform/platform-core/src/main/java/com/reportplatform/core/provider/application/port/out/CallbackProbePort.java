package com.reportplatform.core.provider.application.port.out;

/**
 * US-12: probe (gọi thử) callback URL của provider. Adapter dùng HttpClient.
 * KHÔNG ném khi URL không reachable — trả result để use case dựng cảnh báo.
 */
public interface CallbackProbePort {

    ProbeResult probe(String url);

    /** reachable=false khi timeout/không kết nối được; statusCode/responseTimeMs nullable. */
    record ProbeResult(boolean reachable, Integer statusCode, Long responseTimeMs, String error) {}
}
