package com.tastemap.domain;

import java.util.Map;

public record Recommendation(
        Restaurant restaurant,
        double matchScore,
        String reason,
        Evidence evidence,
        int rankChange
) {
    public record Evidence(
            Map<String, Double> preferenceWeights,
            Map<String, Double> adjustedRatings,
            Map<String, Double> scoreContributions,
            double evidenceScore,
            int reviewCount,
            long verifiedReviewCount
    ) {
    }
}
