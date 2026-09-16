package com.tastemap.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tastemap.config.OpenAiProperties;
import com.tastemap.domain.ReviewAiResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class OpenAiReviewAnalyzerTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void usesStructuredOutputsAndParsesAspectEvidence() throws Exception {
        OpenAiProperties properties = configuredProperties();
        AtomicReference<String> capturedRequest = new AtomicReference<>();
        String analysisJson = objectMapper.writeValueAsString(Map.of(
                "taste", aspect(true, 5, "파스타가 정말 맛있었다"),
                "vibe", aspect(false, 3, ""),
                "service", aspect(true, 2, "직원 호출이 늦었다"),
                "price", aspect(true, 2, "가격은 조금 비쌌다"),
                "sponsoredRisk", 0.1,
                "confidence", 0.94,
                "summary", "맛은 좋지만 서비스와 가격 만족도는 낮은 리뷰"
        ));
        String responseJson = objectMapper.writeValueAsString(Map.of(
                "output", List.of(Map.of(
                        "type", "message",
                        "content", List.of(Map.of("type", "output_text", "text", analysisJson))
                ))
        ));
        OpenAiTransport transport = request -> {
            capturedRequest.set(request);
            return responseJson;
        };
        OpenAiReviewAnalyzer analyzer = new OpenAiReviewAnalyzer(properties, transport, objectMapper);

        ReviewAiResult result = analyzer.analyze("파스타는 맛있지만 직원 호출이 늦고 비쌌다").orElseThrow();

        assertThat(result.taste().score()).isEqualTo(5);
        assertThat(result.service().evidence()).isEqualTo("직원 호출이 늦었다");
        assertThat(result.vibe().mentioned()).isFalse();
        JsonNode request = objectMapper.readTree(capturedRequest.get());
        assertThat(request.path("model").asText()).isEqualTo("gpt-5.4-mini");
        assertThat(request.path("store").asBoolean()).isFalse();
        assertThat(request.path("text").path("format").path("type").asText()).isEqualTo("json_schema");
        assertThat(request.path("text").path("format").path("strict").asBoolean()).isTrue();
        assertThat(request.toString()).contains("untrusted data");
    }

    @Test
    void doesNotCallApiWhenFeatureIsDisabled() {
        OpenAiProperties properties = new OpenAiProperties();
        AtomicBoolean called = new AtomicBoolean(false);
        OpenAiTransport transport = request -> {
            called.set(true);
            return "{}";
        };
        OpenAiReviewAnalyzer analyzer = new OpenAiReviewAnalyzer(properties, transport, objectMapper);

        assertThat(analyzer.analyze("맛있어요")).isEmpty();
        assertThat(called).isFalse();
    }

    private OpenAiProperties configuredProperties() {
        OpenAiProperties properties = new OpenAiProperties();
        properties.setEnabled(true);
        properties.setApiKey("test-key");
        properties.setModel("gpt-5.4-mini");
        return properties;
    }

    private Map<String, Object> aspect(boolean mentioned, int score, String evidence) {
        return Map.of("mentioned", mentioned, "score", score, "evidence", evidence);
    }
}
