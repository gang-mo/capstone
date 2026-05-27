package com.tastemap.repository;

import com.tastemap.domain.Restaurant;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RestaurantRepository extends JpaRepository<Restaurant, String> {
    List<Restaurant> findByRegionOrderByCreatedAtDesc(String region, Pageable pageable);
    List<Restaurant> findByNameContainingIgnoreCaseOrAddressContainingIgnoreCaseOrderByCreatedAtDesc(String name, String address, Pageable pageable);

    @Query("select r from Restaurant r where r.latitude between :south and :north and r.longitude between :west and :east")
    List<Restaurant> findByBounds(@Param("south") double south,
                                  @Param("north") double north,
                                  @Param("west") double west,
                                  @Param("east") double east,
                                  Pageable pageable);

    @Query("select r from Restaurant r where r.region = :region and r.latitude between :south and :north and r.longitude between :west and :east")
    List<Restaurant> findByRegionAndBounds(@Param("region") String region,
                                           @Param("south") double south,
                                           @Param("north") double north,
                                           @Param("west") double west,
                                           @Param("east") double east,
                                           Pageable pageable);

    @Query("select r from Restaurant r where (lower(r.name) like lower(concat('%',:kw,'%')) or lower(r.address) like lower(concat('%',:kw,'%'))) and r.latitude between :south and :north and r.longitude between :west and :east")
    List<Restaurant> findByKeywordAndBounds(@Param("kw") String keyword,
                                           @Param("south") double south,
                                           @Param("north") double north,
                                           @Param("west") double west,
                                           @Param("east") double east,
                                           Pageable pageable);
}
