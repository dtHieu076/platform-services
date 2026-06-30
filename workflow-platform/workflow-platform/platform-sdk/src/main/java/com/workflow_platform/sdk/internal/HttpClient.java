package com.workflow_platform.sdk.internal;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflow_platform.sdk.config.PlatformConfig;
import com.workflow_platform.sdk.exception.PlatformException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class HttpClient {
    private final PlatformConfig config;
    private final ObjectMapper objectMapper;

    public HttpClient(PlatformConfig config) {
        this.config = config;
        this.objectMapper = new ObjectMapper();
    }

    public <T> T post(String path, Object body, Class<T> responseType) {
        try {
            URL url = new URL(config.getUrl() + "/api/v1" + path);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("X-Api-Key", config.getApiKey());
            conn.setConnectTimeout(config.getTimeout());
            conn.setReadTimeout(config.getTimeout());
            conn.setDoOutput(true);

            byte[] input = objectMapper.writeValueAsBytes(body);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(input, 0, input.length);
            }

            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                try (InputStream is = conn.getInputStream()) {
                    return objectMapper.readValue(is, responseType);
                }
            } else {
                throw new PlatformException("HTTP Error: " + code);
            }
        } catch (Exception e) {
            throw new PlatformException("Failed to execute API request: " + e.getMessage());
        }
    }
}
