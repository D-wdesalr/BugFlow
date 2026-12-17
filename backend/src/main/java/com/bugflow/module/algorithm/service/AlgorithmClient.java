package com.bugflow.module.algorithm.service;

import com.bugflow.module.algorithm.dto.AlgorithmDtos.ClassifyPayload;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.ClassifyRawResponse;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.DuplicatePayload;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.DuplicateRawResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * 调用独立部署的 Python 算法服务。调用失败由上层降级到本地实现，保证主流程可用。
 */
@Slf4j
@Component
public class AlgorithmClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String baseUrl;
    private final boolean enabled;
    private final int readTimeoutMs;

    public AlgorithmClient(ObjectMapper objectMapper,
                           @Value("${algorithm.base-url}") String baseUrl,
                           @Value("${algorithm.enabled:true}") boolean enabled,
                           @Value("${algorithm.connect-timeout-ms:1500}") int connectTimeoutMs,
                           @Value("${algorithm.read-timeout-ms:2500}") int readTimeoutMs) {
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.enabled = enabled;
        this.readTimeoutMs = readTimeoutMs;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();
    }

    public DuplicateRawResponse detectDuplicate(DuplicatePayload payload) throws Exception {
        return post("/detect-duplicate", payload, DuplicateRawResponse.class);
    }

    public ClassifyRawResponse classify(ClassifyPayload payload) throws Exception {
        return post("/classify", payload, ClassifyRawResponse.class);
    }

    private <T> T post(String path, Object body, Class<T> responseType) throws Exception {
        if (!enabled) {
            throw new IllegalStateException("算法服务调用已被配置关闭");
        }
        String json = objectMapper.writeValueAsString(body);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofMillis(readTimeoutMs))
                .header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response = httpClient.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) {
            throw new IllegalStateException("算法服务返回状态码 " + response.statusCode());
        }
        T result = objectMapper.readValue(response.body(), responseType);
        log.debug("算法服务调用成功：path={}", path);
        return result;
    }
}
