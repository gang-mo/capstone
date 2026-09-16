package com.tastemap.domain;

public record ReviewAiResult(
        Aspect taste,
        Aspect vibe,
        Aspect service,
        Aspect price,
        double sponsoredRisk,
        double confidence,
        String summary
) {
    public record Aspect(boolean mentioned, int score, String evidence) {
    }
}
