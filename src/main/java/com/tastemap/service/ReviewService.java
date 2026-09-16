package com.tastemap.service;

import com.tastemap.domain.Review;
import com.tastemap.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final IdGenerator idGenerator;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public Review write(String userId, ReviewForm form) {
        boolean verified = form.receiptStoreName() != null
                && !form.receiptStoreName().isBlank()
                && form.receiptVisitedAt() != null
                && form.receiptAmount() != null
                && form.receiptAmount() > 0;
        Review review = reviewRepository.save(new Review(
                idGenerator.create("review"),
                userId,
                form.restaurantId(),
                form.receiptStoreName(),
                form.receiptVisitedAt(),
                form.receiptAmount(),
                form.receiptImageUrl(),
                verified,
                form.tasteRating(),
                form.vibeRating(),
                form.serviceRating(),
                form.priceRating(),
                form.content()
        ));
        eventPublisher.publishEvent(new ReviewCreatedEvent(review.getId()));
        return review;
    }

    @Transactional(readOnly = true)
    public List<Review> byRestaurant(String restaurantId) {
        return reviewRepository.findByRestaurantIdOrderByCreatedAtDesc(restaurantId);
    }

    @Transactional(readOnly = true)
    public List<Review> byUser(String userId) {
        return reviewRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public record ReviewForm(
            String restaurantId,
            String receiptStoreName,
            LocalDate receiptVisitedAt,
            Integer receiptAmount,
            String receiptImageUrl,
            int tasteRating,
            int vibeRating,
            int serviceRating,
            int priceRating,
            String content
    ) {
    }
}
