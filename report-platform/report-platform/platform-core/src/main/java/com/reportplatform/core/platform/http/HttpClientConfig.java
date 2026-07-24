package com.reportplatform.core.platform.http;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class HttpClientConfig {

    @Value("${infra.http.connect-timeout-ms:2000}")
    private long connectTimeoutMs;

    @Value("${infra.http.read-timeout-ms:10000}")
    private long readTimeoutMs;

    @Bean
    public HttpClient platformHttpClient() {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();
    }
}
