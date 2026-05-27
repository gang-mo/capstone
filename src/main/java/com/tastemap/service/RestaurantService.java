package com.tastemap.service;

import com.tastemap.domain.Restaurant;
import com.tastemap.repository.RestaurantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RestaurantService {

    private static final int DEFAULT_LIST_LIMIT = 80;
    private static final int MAX_LIMIT = 250;

    private final RestaurantRepository restaurantRepository;
    private final IdGenerator idGenerator;

    @Transactional(readOnly = true)
    public List<Restaurant> find(String region, String keyword) {
        return find(region, keyword, DEFAULT_LIST_LIMIT);
    }

    @Transactional(readOnly = true)
    public List<Restaurant> find(String region, String keyword, int limit) {
        if (keyword != null && !keyword.isBlank()) {
            return restaurantRepository.findByNameContainingIgnoreCaseOrAddressContainingIgnoreCaseOrderByCreatedAtDesc(keyword, keyword, page(limit));
        }
        if (region != null && !region.isBlank() && !"전체".equals(region)) {
            return restaurantRepository.findByRegionOrderByCreatedAtDesc(region, page(limit));
        }
        return restaurantRepository.findAll(page(limit)).getContent();
    }

    @Transactional(readOnly = true)
    public List<Restaurant> find(String region, String keyword, Double south, Double north, Double west, Double east) {
        return find(region, keyword, south, north, west, east, DEFAULT_LIST_LIMIT);
    }

    @Transactional(readOnly = true)
    public List<Restaurant> find(String region, String keyword, Double south, Double north, Double west, Double east, int limit) {
        boolean hasBounds = south != null && north != null && west != null && east != null;
        if (keyword != null && !keyword.isBlank()) {
            if (hasBounds) {
                return restaurantRepository.findByKeywordAndBounds(keyword, south, north, west, east, page(limit));
            }
            return restaurantRepository.findByNameContainingIgnoreCaseOrAddressContainingIgnoreCaseOrderByCreatedAtDesc(keyword, keyword, page(limit));
        }
        if (hasBounds) {
            if (region != null && !region.isBlank() && !"전체".equals(region)) {
                return restaurantRepository.findByRegionAndBounds(region, south, north, west, east, page(limit));
            }
            return restaurantRepository.findByBounds(south, north, west, east, page(limit));
        }
        if (region != null && !region.isBlank() && !"전체".equals(region)) {
            return restaurantRepository.findByRegionOrderByCreatedAtDesc(region, page(limit));
        }
        return restaurantRepository.findAll(page(limit)).getContent();
    }

    @Transactional(readOnly = true)
    public Restaurant get(String id) {
        return restaurantRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("식당을 찾을 수 없습니다."));
    }

    @Transactional
    public Restaurant create(RestaurantForm form) {
        return restaurantRepository.save(new Restaurant(
                idGenerator.create("restaurant"),
                form.name(),
                form.address(),
                form.region(),
                form.latitude(),
                form.longitude(),
                form.imageUrl(),
                form.categories(),
                form.tags(),
                form.priceLevel()
        ));
    }

    public record RestaurantForm(
            String name,
            String address,
            String region,
            Double latitude,
            Double longitude,
            String imageUrl,
            String categories,
            String tags,
            Integer priceLevel
    ) {
    }

    private PageRequest page(int requestedLimit) {
        int limit = Math.max(1, Math.min(requestedLimit, MAX_LIMIT));
        return PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
