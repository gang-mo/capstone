package com.tastemap.controller;

import com.tastemap.domain.UserAccount;
import com.tastemap.service.PersonalityService;
import com.tastemap.service.RecommendationService;
import com.tastemap.service.RestaurantService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class ApiController {

    private final CurrentUserSupport currentUserSupport;
    private final RestaurantService restaurantService;
    private final PersonalityService personalityService;
    private final RecommendationService recommendationService;

    @GetMapping("/api/restaurants")
    public Map<String, Object> restaurants(@RequestParam(name = "region", defaultValue = "전체") String region,
                                           @RequestParam(name = "keyword", required = false) String keyword,
                                           @RequestParam(name = "south", required = false) Double south,
                                           @RequestParam(name = "north", required = false) Double north,
                                           @RequestParam(name = "west", required = false) Double west,
                                           @RequestParam(name = "east", required = false) Double east,
                                           @RequestParam(name = "limit", defaultValue = "180") int limit) {
        return Map.of("restaurants", restaurantService.find(region, keyword, south, north, west, east, limit));
    }

    @GetMapping("/api/onboarding/questions")
    public Map<String, Object> questions() {
        return Map.of("questions", personalityService.questions());
    }

    @GetMapping("/api/recommendations")
    public Map<String, Object> recommendations(@RequestParam(name = "region", defaultValue = "전체") String region,
                                               HttpSession session) {
        UserAccount user = currentUserSupport.user(session);
        return Map.of(
                "intro", "5축 취향 가중치와 영수증 정보 리뷰를 반영한 설명 가능한 추천입니다.",
                "recommendations", recommendationService.recommend(user, region)
        );
    }
}
