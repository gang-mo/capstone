package com.tastemap.controller;

import com.tastemap.domain.Restaurant;
import com.tastemap.domain.UserAccount;
import com.tastemap.service.FavoriteService;
import com.tastemap.service.PersonalityService;
import com.tastemap.service.RecommendationService;
import com.tastemap.service.ReviewAnalysisService;
import com.tastemap.service.RestaurantService;
import com.tastemap.service.ReviewService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class PageController {

    private final CurrentUserSupport currentUserSupport;
    private final RestaurantService restaurantService;
    private final ReviewService reviewService;
    private final FavoriteService favoriteService;
    private final PersonalityService personalityService;
    private final RecommendationService recommendationService;
    private final ReviewAnalysisService reviewAnalysisService;

    @GetMapping("/")
    public String home(HttpSession session, Model model) {
        UserAccount user = currentUserSupport.user(session);
        model.addAttribute("user", user);
        model.addAttribute("recommendations", recommendationService.recommend(user, "전체"));
        model.addAttribute("restaurants", restaurantService.find("전체", null).stream().limit(8).toList());
        model.addAttribute("active", "home");
        return "home";
    }

    @GetMapping("/restaurants")
    public String restaurants(@RequestParam(name = "region", defaultValue = "전체") String region,
                              @RequestParam(name = "keyword", required = false) String keyword,
                              HttpSession session,
                              Model model) {
        model.addAttribute("user", currentUserSupport.user(session));
        model.addAttribute("restaurants", restaurantService.find(region, keyword));
        model.addAttribute("region", region);
        model.addAttribute("keyword", keyword);
        model.addAttribute("regions", regions());
        model.addAttribute("active", "restaurants");
        return "restaurants";
    }

    @GetMapping("/restaurants/{id}")
    public String restaurant(@PathVariable("id") String id, HttpSession session, Model model) {
        UserAccount user = currentUserSupport.user(session);
        Restaurant restaurant = restaurantService.get(id);
        var reviews = reviewService.byRestaurant(id);
        model.addAttribute("user", user);
        model.addAttribute("restaurant", restaurant);
        model.addAttribute("reviews", reviews);
        model.addAttribute("reviewAnalyses", reviewAnalysisService.byReviews(reviews));
        model.addAttribute("favorite", favoriteService.exists(user.getId(), id));
        model.addAttribute("active", "restaurants");
        return "restaurant-detail";
    }

    @GetMapping("/recommendations")
    public String recommendations(@RequestParam(name = "region", defaultValue = "전체") String region,
                                  HttpSession session,
                                  Model model) {
        UserAccount user = currentUserSupport.user(session);
        model.addAttribute("user", user);
        model.addAttribute("regions", regions());
        model.addAttribute("region", region);
        model.addAttribute("recommendations", recommendationService.recommend(user, region));
        model.addAttribute("active", "ai");
        return "recommendations";
    }

    @GetMapping("/quiz")
    public String quiz(HttpSession session, Model model) {
        UserAccount user = currentUserSupport.currentUser(session).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }
        model.addAttribute("user", user);
        model.addAttribute("questions", personalityService.questions());
        model.addAttribute("active", "mypage");
        return "quiz";
    }

    @GetMapping("/reviews/new")
    public String reviewForm(@RequestParam("restaurantId") String restaurantId, HttpSession session, Model model) {
        UserAccount user = currentUserSupport.currentUser(session).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }
        model.addAttribute("user", user);
        model.addAttribute("restaurant", restaurantService.get(restaurantId));
        model.addAttribute("active", "review");
        return "review-form";
    }

    @GetMapping("/mypage")
    public String mypage(HttpSession session, Model model) {
        UserAccount user = currentUserSupport.currentUser(session).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }
        model.addAttribute("user", user);
        model.addAttribute("reviews", reviewService.byUser(user.getId()));
        model.addAttribute("favorites", favoriteService.restaurants(user.getId()));
        model.addAttribute("active", "mypage");
        return "mypage";
    }

    @GetMapping("/login")
    public String loginForm(HttpSession session, Model model) {
        currentUserSupport.currentUser(session);
        model.addAttribute("active", "login");
        return "login";
    }

    @GetMapping("/signup")
    public String signupForm(Model model) {
        model.addAttribute("active", "login");
        return "signup";
    }

    @GetMapping("/find-id")
    public String findIdForm(Model model) {
        model.addAttribute("active", "login");
        return "find-id";
    }

    @GetMapping("/find-password")
    public String findPasswordForm(Model model) {
        model.addAttribute("active", "login");
        return "find-password";
    }

    private List<String> regions() {
        return List.of("전체", "서울", "부산", "제주", "대전");
    }
}
