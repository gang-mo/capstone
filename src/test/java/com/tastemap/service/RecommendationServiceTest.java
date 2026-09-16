package com.tastemap.service;

import com.tastemap.domain.PersonalityScores;
import com.tastemap.domain.PersonalityType;
import com.tastemap.domain.ProfileResult;
import com.tastemap.domain.Recommendation;
import com.tastemap.domain.Restaurant;
import com.tastemap.domain.Review;
import com.tastemap.domain.UserAccount;
import com.tastemap.repository.RestaurantRepository;
import com.tastemap.repository.ReviewRepository;
import com.tastemap.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RecommendationServiceTest {

    private RestaurantRepository restaurantRepository;
    private ReviewRepository reviewRepository;
    private PersonalityService personalityService;
    private RecommendationService recommendationService;

    @BeforeEach
    void setUp() {
        restaurantRepository = mock(RestaurantRepository.class);
        reviewRepository = mock(ReviewRepository.class);
        personalityService = new PersonalityService(mock(UserAccountRepository.class));
        recommendationService = new RecommendationService(
                restaurantRepository,
                reviewRepository,
                personalityService
        );
    }

    @Test
    void preferenceWeightsAreDirectlyNormalizedFromFiveEqualScaleAnswers() {
        UserAccount user = userWithScores(5, 1, 2, 3, 4);

        Map<String, Double> weights = personalityService.preferenceWeights(user);

        assertThat(weights.values().stream().mapToDouble(Double::doubleValue).sum()).isEqualTo(1.0);
        assertThat(weights.get("맛")).isEqualTo(5.0 / 15.0);
        assertThat(weights.get("분위기")).isEqualTo(1.0 / 15.0);
        assertThat(weights.get("검증도")).isEqualTo(4.0 / 15.0);
    }

    @Test
    void tasteFocusedUserRanksTasteRestaurantAboveVibeRestaurant() {
        Restaurant tastePlace = restaurant("taste", "맛 식당");
        Restaurant vibePlace = restaurant("vibe", "분위기 식당");
        when(restaurantRepository.findAll()).thenReturn(List.of(tastePlace, vibePlace));
        when(reviewRepository.findAll()).thenReturn(List.of(
                review("r1", "taste", 5, 1, 3, 3, true),
                review("r2", "taste", 5, 1, 3, 3, true),
                review("r3", "vibe", 1, 5, 3, 3, true),
                review("r4", "vibe", 1, 5, 3, 3, true)
        ));

        List<Recommendation> result = recommendationService.recommend(userWithScores(5, 1, 1, 1, 1), "전체");

        assertThat(result).extracting(item -> item.restaurant().getId())
                .containsExactly("taste", "vibe");
        assertThat(result.get(0).evidence().scoreContributions().get("맛"))
                .isGreaterThan(result.get(0).evidence().scoreContributions().get("분위기"));
    }

    @Test
    void recommendationExposesCompleteEvidenceAndBoundedScore() {
        Restaurant restaurant = restaurant("r", "근거 식당");
        when(restaurantRepository.findAll()).thenReturn(List.of(restaurant));
        when(reviewRepository.findAll()).thenReturn(List.of(
                review("r1", "r", 5, 4, 3, 2, true)
        ));

        Recommendation result = recommendationService.recommend(userWithScores(3, 3, 3, 3, 3), "전체").get(0);

        assertThat(result.matchScore()).isBetween(0.0, 100.0);
        assertThat(result.evidence().preferenceWeights()).hasSize(5);
        assertThat(result.evidence().adjustedRatings()).hasSize(4);
        assertThat(result.evidence().reviewCount()).isEqualTo(1);
        assertThat(result.evidence().verifiedReviewCount()).isEqualTo(1);
    }

    private UserAccount userWithScores(int taste, int vibe, int price, int service, int trust) {
        UserAccount user = new UserAccount("user", "user@example.com", "tester", "password");
        user.applyProfile(new ProfileResult(
                new PersonalityScores(taste, vibe, price, service, trust, 0, 0),
                new PersonalityType("test", "테스트 유형", "", "taste")
        ));
        return user;
    }

    private Restaurant restaurant(String id, String name) {
        return new Restaurant(id, name, "서울 테스트구", "서울", 37.0, 127.0, null, "한식", "테스트", 2);
    }

    private Review review(String id, String restaurantId, int taste, int vibe, int service, int price, boolean verified) {
        return new Review(
                id,
                "user",
                restaurantId,
                "테스트 식당",
                LocalDate.of(2026, 9, 1),
                10000,
                "receipt.jpg",
                verified,
                taste,
                vibe,
                service,
                price,
                "테스트 리뷰"
        );
    }
}
