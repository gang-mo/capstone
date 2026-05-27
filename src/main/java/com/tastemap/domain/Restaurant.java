package com.tastemap.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Getter
@Entity
@Table(name = "restaurants")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Restaurant {

    @Id
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String region;

    private Double latitude;
    private Double longitude;
    private String imageUrl;
    private String categories;
    private String tags;
    private Integer priceLevel;
    private LocalDateTime createdAt;

    public Restaurant(String id, String name, String address, String region, Double latitude, Double longitude,
                      String imageUrl, String categories, String tags, Integer priceLevel) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.region = region;
        this.latitude = latitude;
        this.longitude = longitude;
        this.imageUrl = imageUrl;
        this.categories = categories;
        this.tags = tags;
        this.priceLevel = priceLevel;
        this.createdAt = LocalDateTime.now();
    }

    public List<String> tagList() {
        if (tags == null || tags.isBlank()) {
            return List.of();
        }
        return Arrays.stream(tags.split(","))
                .map(String::trim)
                .filter(tag -> !tag.isBlank())
                .toList();
    }
}
