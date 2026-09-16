package com.tastemap.controller;

import java.time.LocalDate;
import java.util.List;

import jakarta.servlet.http.HttpSession;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.tastemap.domain.UserAccount;
import com.tastemap.service.AuthService;
import com.tastemap.service.FavoriteService;
import com.tastemap.service.PersonalityService;
import com.tastemap.service.RestaurantService;
import com.tastemap.service.ReviewService;

import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class FormController {

    private final CurrentUserSupport currentUserSupport;
    private final AuthService authService;
    private final PersonalityService personalityService;
    private final ReviewService reviewService;
    private final FavoriteService favoriteService;
    private final RestaurantService restaurantService;

    @PostMapping("/auth/signup")
    public String signup(@RequestParam("loginId") String loginId,
                         @RequestParam("email") String email,
                         @RequestParam("password") String password,
                         @RequestParam("passwordConfirm") String passwordConfirm,
                         @RequestParam("nickname") String nickname,
                         HttpSession session,
                         Model model) {
        try {
            UserAccount user = authService.signup(loginId, email, password, passwordConfirm, nickname);
            currentUserSupport.login(session, user);
            return "redirect:/quiz";
        } catch (IllegalArgumentException e) {
            model.addAttribute("active", "login");
            model.addAttribute("error", e.getMessage());
            return "signup";
        }
    }
 
    @PostMapping("/auth/login")
    public String login(@RequestParam("loginId") String loginId,
                        @RequestParam("password") String password,
                        HttpSession session,
                        Model model) {
        try {
            UserAccount user = authService.login(loginId, password);
            currentUserSupport.login(session, user);
            return "redirect:/";
        } catch (IllegalArgumentException e) {
            model.addAttribute("active", "login");
            model.addAttribute("error", e.getMessage());
            return "login";
        }
    }

    @PostMapping("/auth/logout")
    public String logout(HttpSession session) {
        currentUserSupport.logout(session);
        return "redirect:/login";
    }

    @PostMapping("/auth/find-id")
    public String findId(@RequestParam("nickname") String nickname,
                         @RequestParam("email") String email,
                         Model model) {
        model.addAttribute("active", "login");
        try {
            model.addAttribute("foundLoginId", authService.findLoginId(nickname, email));
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        }
        return "find-id";
    }

    @PostMapping("/auth/reset-password")
    public String resetPassword(@RequestParam("loginId") String loginId,
                                @RequestParam("email") String email,
                                @RequestParam("password") String password,
                                @RequestParam("passwordConfirm") String passwordConfirm,
                                Model model) {
        model.addAttribute("active", "login");
        try {
            authService.resetPassword(loginId, email, password, passwordConfirm);
            model.addAttribute("message", "새 비밀번호로 변경되었습니다.");
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        }
        return "find-password";
    }

    @PostMapping("/quiz")
    public String saveQuiz(@RequestParam("answers") List<String> answers, HttpSession session) {
        UserAccount user = currentUserSupport.currentUser(session).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }
        personalityService.saveAnswers(user.getId(), answers);
        return "redirect:/recommendations";
    }

    @PostMapping("/reviews")
    public String writeReview(@RequestParam("restaurantId") String restaurantId,
                              @RequestParam("receiptStoreName") String receiptStoreName,
                              @RequestParam("receiptVisitedAt") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate receiptVisitedAt,
                              @RequestParam("receiptAmount") Integer receiptAmount,
                              @RequestParam(name = "receiptImageUrl", required = false) String receiptImageUrl,
                              @RequestParam("tasteRating") int tasteRating,
                              @RequestParam("vibeRating") int vibeRating,
                              @RequestParam("serviceRating") int serviceRating,
                              @RequestParam("priceRating") int priceRating,
                              @RequestParam(name = "content", required = false) String content,
                              HttpSession session) {
        UserAccount user = currentUserSupport.currentUser(session).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }
        reviewService.write(user.getId(), new ReviewService.ReviewForm(
                restaurantId,
                receiptStoreName,
                receiptVisitedAt,
                receiptAmount,
                receiptImageUrl,
                tasteRating,
                vibeRating,
                serviceRating,
                priceRating,
                content
        ));
        return "redirect:/restaurants/" + restaurantId;
    }

    @PostMapping("/favorites/toggle")
    public String toggleFavorite(@RequestParam("restaurantId") String restaurantId, HttpSession session) {
        UserAccount user = currentUserSupport.currentUser(session).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }
        favoriteService.toggle(user.getId(), restaurantId);
        return "redirect:/restaurants/" + restaurantId;
    }

    @PostMapping("/restaurants")
    public String createRestaurant(@RequestParam("name") String name,
                                   @RequestParam("address") String address,
                                   @RequestParam("region") String region,
                                   @RequestParam(name = "latitude", required = false) Double latitude,
                                   @RequestParam(name = "longitude", required = false) Double longitude,
                                   @RequestParam(name = "imageUrl", required = false) String imageUrl,
                                   @RequestParam(name = "categories", required = false) String categories,
                                   @RequestParam(name = "tags", required = false) String tags,
                                   @RequestParam(name = "priceLevel", defaultValue = "2") Integer priceLevel) {
        restaurantService.create(new RestaurantService.RestaurantForm(
                name, address, region, latitude, longitude, imageUrl, categories, tags, priceLevel
        ));
        return "redirect:/restaurants?region=" + region;
    }
}
