package com.tastemap.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "reviews")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Review {

    @Id
    private String id;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String restaurantId;

    private String receiptStoreName;
    private LocalDate receiptVisitedAt;
    private Integer receiptAmount;
    private String receiptImageUrl;
    private boolean receiptVerified;
    private int tasteRating;
    private int vibeRating;
    private int serviceRating;
    private int priceRating;

    @Column(length = 1000)
    private String content;

    private LocalDateTime createdAt;

    public Review(String id, String userId, String restaurantId, String receiptStoreName, LocalDate receiptVisitedAt,
                  Integer receiptAmount, String receiptImageUrl, boolean receiptVerified, int tasteRating,
                  int vibeRating, int serviceRating, int priceRating, String content) {
        this.id = id;
        this.userId = userId;
        this.restaurantId = restaurantId;
        this.receiptStoreName = receiptStoreName;
        this.receiptVisitedAt = receiptVisitedAt;
        this.receiptAmount = receiptAmount;
        this.receiptImageUrl = receiptImageUrl;
        this.receiptVerified = receiptVerified;
        this.tasteRating = tasteRating;
        this.vibeRating = vibeRating;
        this.serviceRating = serviceRating;
        this.priceRating = priceRating;
        this.content = content;
        this.createdAt = LocalDateTime.now();
    }

    public double averageRating() {
        return (tasteRating + vibeRating + serviceRating + priceRating) / 4.0;
    }
}
