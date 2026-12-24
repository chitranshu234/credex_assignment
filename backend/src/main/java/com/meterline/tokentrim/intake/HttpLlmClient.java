package com.meterline.tokentrim.intake;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.meterline.tokentrim.config.AppProperties;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Lightweight zero-dependency HTTP client supporting OpenAI, Google Gemini, and Anthropic APIs
 * with strict request timeouts and JSON output enforcement.
 */
@Component
public class HttpLlmClient implements LlmClient {

    private static final BigDecimal ONE_MILLION = new BigDecimal("1000000");

    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public HttpLlmClient(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public LlmCompletionResult parseWorkloadToJson(String systemPrompt, String userDescription) {
        AppProperties.AiConfig ai = properties.ai();
        String provider = ai.provider() == null ? "openai" : ai.provider().trim().toLowerCase(Locale.ROOT);
        int timeoutMs = ai.timeoutMs() > 0 ? ai.timeoutMs() : 12_000;

        return switch (provider) {
            case "gemini", "google" -> callGemini(ai, systemPrompt, userDescription, timeoutMs);
            case "anthropic", "claude" -> callAnthropic(ai, systemPrompt, userDescription, timeoutMs);
            default -> callOpenAi(ai, systemPrompt, userDescription, timeoutMs);
        };
    }

    private LlmCompletionResult callOpenAi(AppProperties.AiConfig ai, String systemPrompt, String userDescription, int timeoutMs) {
        try {
            String model = (ai.model() == null || ai.model().isBlank()) ? "gpt-6-luna" : ai.model();
            String endpoint = resolveOpenAiEndpoint(ai.baseUrl());
            Map<String, Object> body = Map.of(
                    "model", model,
                    "temperature", 0.1,
                    "max_tokens", 1200,
                    "response_format", Map.of("type", "json_object"),
                    "messages", List.of(
                            Map.of("role", "system", "content", systemPrompt),
                            Map.of("role", "user", "content", userDescription)
                    )
            );
            String json = objectMapper.writeValueAsString(body);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + ai.apiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                throw new IllegalStateException("OpenAI API returned HTTP " + resp.statusCode());
            }
            JsonNode root = objectMapper.readTree(resp.body());
            String content = root.path("choices").path(0).path("message").path("content").asText();
            long inTok = root.path("usage").path("prompt_tokens").asLong(600);
            long outTok = root.path("usage").path("completion_tokens").asLong(400);
            return new LlmCompletionResult(content, estimateCostUsd(inTok, outTok));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("OpenAI request interrupted", ex);
        } catch (IOException ex) {
            throw new IllegalStateException("OpenAI request failed: " + ex.getMessage(), ex);
        }
    }

    private LlmCompletionResult callGemini(AppProperties.AiConfig ai, String systemPrompt, String userDescription, int timeoutMs) {
        try {
            String model = (ai.model() == null || ai.model().isBlank()) ? "gemini-3.5-flash-lite" : ai.model();
            Map<String, Object> body = Map.of(
                    "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                    "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", userDescription)))),
                    "generationConfig", Map.of(
                            "temperature", 0.1,
                            "maxOutputTokens", 1200,
                            "responseMimeType", "application/json"
                    )
            );
            String json = objectMapper.writeValueAsString(body);
            URI uri = URI.create("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent");
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(uri)
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", ai.apiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                throw new IllegalStateException("Gemini API returned HTTP " + resp.statusCode());
            }
            JsonNode root = objectMapper.readTree(resp.body());
            String content = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText();
            long inTok = root.path("usageMetadata").path("promptTokenCount").asLong(600);
            long outTok = root.path("usageMetadata").path("candidatesTokenCount").asLong(400);
            return new LlmCompletionResult(content, estimateCostUsd(inTok, outTok));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Gemini request interrupted", ex);
        } catch (IOException ex) {
            throw new IllegalStateException("Gemini request failed: " + ex.getMessage(), ex);
        }
    }

    private LlmCompletionResult callAnthropic(AppProperties.AiConfig ai, String systemPrompt, String userDescription, int timeoutMs) {
        try {
            String model = (ai.model() == null || ai.model().isBlank()) ? "claude-haiku-5-5" : ai.model();
            Map<String, Object> body = Map.of(
                    "model", model,
                    "max_tokens", 1200,
                    "temperature", 0.1,
                    "system", systemPrompt,
                    "messages", List.of(Map.of("role", "user", "content", userDescription))
            );
            String json = objectMapper.writeValueAsString(body);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.anthropic.com/v1/messages"))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("Content-Type", "application/json")
                    .header("x-api-key", ai.apiKey())
                    .header("anthropic-version", "2023-06-01")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                throw new IllegalStateException("Anthropic API returned HTTP " + resp.statusCode());
            }
            JsonNode root = objectMapper.readTree(resp.body());
            String content = root.path("content").path(0).path("text").asText();
            long inTok = root.path("usage").path("input_tokens").asLong(600);
            long outTok = root.path("usage").path("output_tokens").asLong(400);
            return new LlmCompletionResult(content, estimateCostUsd(inTok, outTok));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Anthropic request interrupted", ex);
        } catch (IOException ex) {
            throw new IllegalStateException("Anthropic request failed: " + ex.getMessage(), ex);
        }
    }

    // Conservative ceiling cost estimate ($0.50/1M in, $2.50/1M out) for daily cap tracking
    private BigDecimal estimateCostUsd(long inputTokens, long outputTokens) {
        BigDecimal in = BigDecimal.valueOf(inputTokens).divide(ONE_MILLION, MathContext.DECIMAL64)
                .multiply(new BigDecimal("0.50"));
        BigDecimal out = BigDecimal.valueOf(outputTokens).divide(ONE_MILLION, MathContext.DECIMAL64)
                .multiply(new BigDecimal("2.50"));
        return in.add(out).max(new BigDecimal("0.000500"));
    }

    static String resolveOpenAiEndpoint(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return "https://api.openai.com/v1/chat/completions";
        }
        String trimmed = baseUrl.trim().replaceAll("/+$", "");
        if (trimmed.endsWith("/chat/completions")) {
            return trimmed;
        }
        return trimmed + "/chat/completions";
    }
}
