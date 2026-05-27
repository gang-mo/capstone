package com.tastemap.repository;

import com.tastemap.domain.Review;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, String> {
    List<Review> findByRestaurantIdOrderByCreatedAtDesc(String restaurantId);
    List<Review> findByUserIdOrderByCreatedAtDesc(String userId);
    long countByRestaurantIdAndReceiptVerifiedTrue(String restaurantId);
}
