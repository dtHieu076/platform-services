package com.reportplatform.core.provider.infrastructure.callback;

import com.reportplatform.core.provider.application.port.out.CallbackProbePort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;

/**
 * §6 R9 adapter — probe callback bằng java.net.http.HttpClient (dùng bean platformHttpClient).
 * GET với timeout ngắn; mọi lỗi mạng → reachable=false (không ném).
 */
public final class HttpCallbackProbeAdapter implements CallbackProbePort {

    private final HttpClient httpClient;
    private final Duration timeout;

    public HttpCallbackProbeAdapter(HttpClient httpClient, Duration timeout) {
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
        this.timeout = Objects.requireNonNull(timeout, "timeout");
    }

    @Override
    public ProbeResult probe(String url) {
        long start = System.nanoTime();
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(timeout)
                    .method("GET", HttpRequest.BodyPublishers.noBody())
                    .build();
            HttpResponse<Void> resp = httpClient.send(req, HttpResponse.BodyHandlers.discarding());
            long ms = (System.nanoTime() - start) / 1_000_000L;
            return new ProbeResult(true, resp.statusCode(), ms, null);
        } catch (Exception e) {
            long ms = (System.nanoTime() - start) / 1_000_000L;
            return new ProbeResult(false, null, ms, e.getClass().getSimpleName());
        }
    }
}
