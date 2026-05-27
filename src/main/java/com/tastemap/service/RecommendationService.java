package com.tastemap.service;

import com.tastemap.domain.Recommendation;
import com.tastemap.domain.Restaurant;
import com.tastemap.domain.Review;
import com.tastemap.domain.UserAccount;
import com.tastemap.repository.RestaurantRepository;
import com.tastemap.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RecommendationService {

    private final RestaurantRepository restaurantRepository;
    private final ReviewRepository reviewRepository;

    @Transactional(readOnly = true)
    public List<Recommendation> recommend(UserAccount user, String region) {
        return restaurantRepository.findAll().stream()
                .filter(restaurant -> region == null || region.isBlank() || "전체".equals(region) || restaurant.getRegion().equals(region))
                .map(restaurant -> new Recommendation(restaurant, score(user, restaurant), reason(user, restaurant)))
                .sorted(Comparator.comparingDouble(Recommendation::matchScore).reversed())
                .limit(10)
                .toList();
    }

    private double score(UserAccount user, Restaurant restaurant) {
        List<Review> reviews = reviewRepository.findByRestaurantIdOrderByCreatedAtDesc(restaurant.getId());
        double taste = average(reviews, "taste");
        double vibe = average(reviews, "vibe");
        double service = average(reviews, "service");
        double price = average(reviews, "price");
        long receipts = reviews.stream().filter(Review::isReceiptVerified).count();
        String type = user != null && user.getProfileTypeKey() != null ? user.getProfileTypeKey() : "flavor_hunter";
        return switch (type) {
            case "mood_curator" -> taste * 1.4 + vibe * 4.0 + service * 1.2 + price * 0.8 + receipts * 1.2;
            case "value_optimizer" -> taste * 1.5 + vibe * 0.8 + service * 1.0 + price * 4.0 + receipts * 1.4;
            case "comfort_regular" -> taste * 1.8 + vibe * 1.2 + service * 2.4 + price * 1.2 + receipts * 3.0;
            default -> taste * 4.0 + vibe * 1.2 + service * 1.2 + price * 1.0 + receipts * 1.5;
        };
    }

    private double average(List<Review> reviews, String key) {
        if (reviews.isEmpty()) {
            return 3.0;
        }
        return reviews.stream().mapToInt(review -> switch (key) {
            case "vibe" -> review.getVibeRating();
            case "service" -> review.getServiceRating();
            case "price" -> review.getPriceRating();
            default -> review.getTasteRating();
        }).average().orElse(3.0);
    }

    private String reason(UserAccount user, Restaurant restaurant) {
        String typeName = user != null && user.getProfileTypeName() != null ? user.getProfileTypeName() : "맛 중심 탐험가";
        long receipts = reviewRepository.countByRestaurantIdAndReceiptVerifiedTrue(restaurant.getId());
        String tagText = restaurant.tagList().isEmpty() ? "균형 잡힌 리뷰" : String.join(", ", restaurant.tagList().stream().limit(2).toList());
        return typeName + " 성향에 맞는 " + tagText + " 포인트와 영수증 인증 리뷰 " + receipts + "개를 반영했어요.";
    }
}
