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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class RecommendationService {

    private final RestaurantRepository restaurantRepository;
    private final ReviewRepository reviewRepository;
    private final PersonalityService personalityService;

    private static final double NEUTRAL_RATING = 3.0;
    private static final double PRIOR_REVIEW_COUNT = 5.0;

    @Transactional(readOnly = true)
    public List<Recommendation> recommend(UserAccount user, String region) {
        Map<String, List<Review>> reviewsByRestaurant = reviewRepository.findAll().stream()
                .collect(java.util.stream.Collectors.groupingBy(Review::getRestaurantId));
        List<ScoredRestaurant> scored = restaurantRepository.findAll().stream()
                .filter(restaurant -> region == null || region.isBlank() || "전체".equals(region) || restaurant.getRegion().equals(region))
                .map(restaurant -> score(user, restaurant, reviewsByRestaurant.getOrDefault(restaurant.getId(), List.of())))
                .toList();

        Map<String, Integer> baselineRanks = baselineRanks(scored);
        List<ScoredRestaurant> personalized = scored.stream()
                .sorted(Comparator.comparingDouble(ScoredRestaurant::matchScore).reversed())
                .toList();

        return IntStream.range(0, personalized.size())
                .mapToObj(index -> {
                    ScoredRestaurant item = personalized.get(index);
                    int personalizedRank = index + 1;
                    int rankChange = baselineRanks.get(item.restaurant().getId()) - personalizedRank;
                    return new Recommendation(
                            item.restaurant(),
                            item.matchScore(),
                            reason(user, item),
                            item.evidence(),
                            rankChange
                    );
                })
                .limit(10)
                .toList();
    }

    private ScoredRestaurant score(UserAccount user, Restaurant restaurant, List<Review> reviews) {
        Map<String, Double> weights = personalityService.preferenceWeights(user);
        Map<String, Double> ratings = new LinkedHashMap<>();
        ratings.put("맛", bayesianAverage(reviews, "taste"));
        ratings.put("분위기", bayesianAverage(reviews, "vibe"));
        ratings.put("가성비", bayesianAverage(reviews, "price"));
        ratings.put("서비스", bayesianAverage(reviews, "service"));

        long receipts = reviews.stream().filter(Review::isReceiptVerified).count();
        double verifiedRatio = reviews.isEmpty() ? 0 : (double) receipts / reviews.size();
        double sampleConfidence = 1 - Math.exp(-reviews.size() / PRIOR_REVIEW_COUNT);
        double evidenceScore = 100 * verifiedRatio * sampleConfidence;

        Map<String, Double> contributions = new LinkedHashMap<>();
        ratings.forEach((key, rating) -> contributions.put(key, weights.get(key) * (rating / 5.0) * 100));
        contributions.put("검증도", weights.get("검증도") * evidenceScore);
        double matchScore = contributions.values().stream().mapToDouble(Double::doubleValue).sum();
        double baselineScore = ratings.values().stream().mapToDouble(Double::doubleValue).average().orElse(NEUTRAL_RATING) / 5.0 * 100;

        return new ScoredRestaurant(
                restaurant,
                round(matchScore),
                baselineScore,
                new Recommendation.Evidence(
                        roundedMap(weights, 100),
                        roundedMap(ratings, 1),
                        roundedMap(contributions, 1),
                        round(evidenceScore),
                        reviews.size(),
                        receipts
                )
        );
    }

    private double bayesianAverage(List<Review> reviews, String key) {
        double reviewSum = reviews.stream().mapToInt(review -> switch (key) {
            case "vibe" -> review.getVibeRating();
            case "service" -> review.getServiceRating();
            case "price" -> review.getPriceRating();
            default -> review.getTasteRating();
        }).sum();
        return (NEUTRAL_RATING * PRIOR_REVIEW_COUNT + reviewSum) / (PRIOR_REVIEW_COUNT + reviews.size());
    }

    private Map<String, Integer> baselineRanks(List<ScoredRestaurant> scored) {
        List<ScoredRestaurant> baseline = scored.stream()
                .sorted(Comparator.comparingDouble(ScoredRestaurant::baselineScore).reversed())
                .toList();
        Map<String, Integer> ranks = new HashMap<>();
        IntStream.range(0, baseline.size()).forEach(index -> ranks.put(baseline.get(index).restaurant().getId(), index + 1));
        return ranks;
    }

    private String reason(UserAccount user, ScoredRestaurant item) {
        String typeName = user != null && user.getProfileTypeName() != null ? user.getProfileTypeName() : "맛 중심 탐험가";
        String strongest = item.evidence().scoreContributions().entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("맛");
        return typeName + "의 가중치에서 '" + strongest + "' 기여도가 가장 높았고, 영수증 정보 리뷰 "
                + item.evidence().verifiedReviewCount() + "개를 반영했어요.";
    }

    private Map<String, Double> roundedMap(Map<String, Double> source, double multiplier) {
        Map<String, Double> result = new LinkedHashMap<>();
        source.forEach((key, value) -> result.put(key, round(value * multiplier)));
        return result;
    }

    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private record ScoredRestaurant(
            Restaurant restaurant,
            double matchScore,
            double baselineScore,
            Recommendation.Evidence evidence
    ) {
    }
}
