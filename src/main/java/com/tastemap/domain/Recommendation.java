package com.tastemap.domain;

public record Recommendation(Restaurant restaurant, double matchScore, String reason) {
}
