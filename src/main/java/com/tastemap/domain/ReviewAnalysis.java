package com.tastemap.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "review_analyses")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReviewAnalysis {

    @Id
    private String reviewId;

    @Column(nullable = false)
    private String model;

    @Column(nullable = false)
    private String promptVersion;

    private boolean tasteMentioned;
    private int tasteScore;
    @Column(length = 500)
    private String tasteEvidence;

    private boolean vibeMentioned;
    private int vibeScore;
    @Column(length = 500)
    private String vibeEvidence;

    private boolean serviceMentioned;
    private int serviceScore;
    @Column(length = 500)
    private String serviceEvidence;

    private boolean priceMentioned;
    private int priceScore;
    @Column(length = 500)
    private String priceEvidence;

    private double sponsoredRisk;
    private double confidence;

    @Column(length = 1000)
    private String summary;

    private LocalDateTime createdAt;

    public ReviewAnalysis(String reviewId, String model, String promptVersion, ReviewAiResult result) {
        this.reviewId = reviewId;
        this.model = model;
        this.promptVersion = promptVersion;
        this.tasteMentioned = result.taste().mentioned();
        this.tasteScore = result.taste().score();
        this.tasteEvidence = result.taste().evidence();
        this.vibeMentioned = result.vibe().mentioned();
        this.vibeScore = result.vibe().score();
        this.vibeEvidence = result.vibe().evidence();
        this.serviceMentioned = result.service().mentioned();
        this.serviceScore = result.service().score();
        this.serviceEvidence = result.service().evidence();
        this.priceMentioned = result.price().mentioned();
        this.priceScore = result.price().score();
        this.priceEvidence = result.price().evidence();
        this.sponsoredRisk = result.sponsoredRisk();
        this.confidence = result.confidence();
        this.summary = result.summary();
        this.createdAt = LocalDateTime.now();
    }
}
