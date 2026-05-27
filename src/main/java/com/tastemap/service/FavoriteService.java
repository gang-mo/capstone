package com.tastemap.service;

import com.tastemap.domain.Favorite;
import com.tastemap.domain.Restaurant;
import com.tastemap.repository.FavoriteRepository;
import com.tastemap.repository.RestaurantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final RestaurantRepository restaurantRepository;
    private final IdGenerator idGenerator;

    @Transactional
    public void toggle(String userId, String restaurantId) {
        favoriteRepository.findByUserIdAndRestaurantId(userId, restaurantId)
                .ifPresentOrElse(
                        favoriteRepository::delete,
                        () -> favoriteRepository.save(new Favorite(idGenerator.create("favorite"), userId, restaurantId))
                );
    }

    @Transactional(readOnly = true)
    public List<Restaurant> restaurants(String userId) {
        List<String> ids = favoriteRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(Favorite::getRestaurantId)
                .toList();
        return restaurantRepository.findAllById(ids);
    }

    @Transactional(readOnly = true)
    public boolean exists(String userId, String restaurantId) {
        return favoriteRepository.findByUserIdAndRestaurantId(userId, restaurantId).isPresent();
    }
}
