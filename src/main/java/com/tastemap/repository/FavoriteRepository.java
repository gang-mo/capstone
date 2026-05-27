package com.tastemap.repository;

import com.tastemap.domain.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, String> {
    List<Favorite> findByUserIdOrderByCreatedAtDesc(String userId);
    Optional<Favorite> findByUserIdAndRestaurantId(String userId, String restaurantId);
    void deleteByUserIdAndRestaurantId(String userId, String restaurantId);
}
