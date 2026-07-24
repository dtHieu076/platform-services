package com.workflowplatform.core.infrastructure.http;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/** Default implementation of {@link HttpProbeService} using the JDK built-in HttpClient. */
@Slf4j
@Service
public class HttpProbeServiceImpl implements HttpProbeService {

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @Override
    public ProbeResult get(String url, Duration timeout) {
        long start = System.currentTimeMillis();
        try {
            // Step 1: build and send a plain GET request
            HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(timeout).GET().build();
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());

            // Step 2: any 2xx/3xx response counts as a reachable endpoint
            long latency = System.currentTimeMillis() - start;
            boolean success = response.statusCode() < 400;
            return new ProbeResult(success, response.statusCode(), latency, success ? null : "HTTP " + response.statusCode());
        } catch (Exception ex) {
            long latency = System.currentTimeMillis() - start;
            log.warn("HTTP GET probe to [{}] failed", url, ex);
            return new ProbeResult(false, 0, latency, ex.getMessage());
        }
    }

    @Override
    public ProbeResult postJson(String url, String jsonBody, Map<String, String> headers, Duration timeout) {
        long start = System.currentTimeMillis();
        try {
            // Step 1: build the POST request with a JSON content type and any extra headers (e.g. HMAC signature)
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody));
            headers.forEach(builder::header);

            // Step 2: send and evaluate the response
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            long latency = System.currentTimeMillis() - start;
            boolean success = response.statusCode() < 400;
            return new ProbeResult(success, response.statusCode(), latency, success ? null : "HTTP " + response.statusCode());
        } catch (Exception ex) {
            long latency = System.currentTimeMillis() - start;
            log.warn("HTTP POST probe to [{}] failed", url, ex);
            return new ProbeResult(false, 0, latency, ex.getMessage());
        }
    }
}
