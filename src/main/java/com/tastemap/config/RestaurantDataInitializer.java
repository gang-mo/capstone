package com.tastemap.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tastemap.domain.Restaurant;
import com.tastemap.repository.RestaurantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class RestaurantDataInitializer implements ApplicationRunner {

    private static final List<String> REGIONS = List.of(
            "서울", "부산", "대구", "인천", "광주", "대전", "울산", "제주", "세종",
            "경기", "강원", "충북", "충남", "전북", "전남", "경북", "경남"
    );

    private final RestaurantRepository restaurantRepository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        ClassPathResource resource = new ClassPathResource("data/korea_restaurants_minimal.json");
        if (!resource.exists()) {
            log.warn("Restaurant data file not found: {}", resource.getPath());
            return;
        }

        try (InputStream inputStream = resource.getInputStream()) {
            JsonNode root = objectMapper.readTree(inputStream);
            if (!root.isArray()) {
                log.warn("Restaurant data file is not an array: {}", resource.getPath());
                return;
            }

            int total = root.size();
            List<Restaurant> toSave = new ArrayList<>();
            for (JsonNode item : root) {
                String id = item.path("id").asText(null);
                if (id == null || id.isBlank()) continue;
                if (restaurantRepository.existsById(id)) continue;

                String name = item.path("name").asText();
                String addr1 = item.path("addressInfo").path("addr1").asText();
                String addr2 = item.path("addressInfo").path("addr2").asText();
                String address = buildAddress(addr1, addr2);
                String region = extractRegion(address);
                Double latitude = item.path("coordinateInfo").path("mapy").isNumber() ? item.path("coordinateInfo").path("mapy").doubleValue() : null;
                Double longitude = item.path("coordinateInfo").path("mapx").isNumber() ? item.path("coordinateInfo").path("mapx").doubleValue() : null;
                String imageUrl = item.path("imageInfo").path("representativeImage").asText().trim();

                toSave.add(new Restaurant(
                        id,
                        name,
                        address,
                        region,
                        latitude,
                        longitude,
                        imageUrl.isBlank() ? null : imageUrl,
                        null,
                        null,
                        null
                ));
            }

            if (!toSave.isEmpty()) {
                restaurantRepository.saveAll(toSave);
            }
            log.info("Processed {} entries from {}, inserted={} new, skipped={}", total, resource.getPath(), toSave.size(), total - toSave.size());
        }
    }

    private String buildAddress(String addr1, String addr2) {
        return List.of(addr1, addr2).stream()
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.joining(" "));
    }

    private String extractRegion(String address) {
        if (address == null || address.isBlank()) {
            return "기타";
        }
        for (String region : REGIONS) {
            if (address.contains(region)) {
                return region;
            }
        }
        String firstToken = address.split("\\s+")[0];
        if (firstToken.endsWith("특별시")) {
            return firstToken.replace("특별시", "");
        }
        if (firstToken.endsWith("광역시")) {
            return firstToken.replace("광역시", "");
        }
        if (firstToken.endsWith("도")) {
            return firstToken.replace("도", "");
        }
        return firstToken;
    }
}
