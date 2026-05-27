package com.tastemap.service;

import com.tastemap.domain.PersonalityScores;
import com.tastemap.domain.PersonalityType;
import com.tastemap.domain.ProfileResult;
import com.tastemap.domain.UserAccount;
import com.tastemap.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PersonalityService {

    private final UserAccountRepository userAccountRepository;

    private final List<PersonalityType> types = List.of(
            new PersonalityType("flavor_hunter", "맛 중심 탐험가", "음식의 완성도와 재방문 의사를 가장 강하게 보는 타입입니다.", "taste"),
            new PersonalityType("mood_curator", "분위기 큐레이터", "공간, 조명, 동선처럼 식사의 장면을 중요하게 보는 타입입니다.", "vibe"),
            new PersonalityType("value_optimizer", "가성비 설계자", "가격 대비 만족도와 실속을 똑똑하게 따지는 타입입니다.", "price"),
            new PersonalityType("comfort_regular", "안심 단골러", "인증된 리뷰와 안정적인 서비스를 선호하는 타입입니다.", "trust")
    );

    public List<Question> questions() {
        return List.of(
                new Question("q1", "새 식당을 고를 때 제일 먼저 보는 것은?", List.of(
                        new Option("taste", "음식 자체가 맛있어야 한다", Map.of("taste", 3)),
                        new Option("vibe", "공간과 분위기가 좋아야 한다", Map.of("vibe", 3)),
                        new Option("price", "가격 대비 만족도가 중요하다", Map.of("price", 3))
                )),
                new Question("q2", "리뷰에서 가장 신뢰하는 말은?", List.of(
                        new Option("service", "직원이 친절하고 응대가 빠르다", Map.of("service", 3)),
                        new Option("trust", "영수증 인증 리뷰가 많다", Map.of("trust", 3)),
                        new Option("social", "친구들이 같이 가기 좋다고 한다", Map.of("social", 3))
                )),
                new Question("q3", "주말 저녁에 더 끌리는 선택은?", List.of(
                        new Option("adventure", "처음 가보는 숨은 맛집", Map.of("adventure", 3)),
                        new Option("comfort", "실패 없는 단골 맛집", Map.of("taste", 1, "trust", 2)),
                        new Option("photo", "사진이 잘 나오는 공간", Map.of("vibe", 2, "social", 1))
                ))
        );
    }

    @Transactional
    public ProfileResult saveAnswers(String userId, List<String> optionIds) {
        Map<String, Integer> scores = new LinkedHashMap<>();
        for (String key : List.of("taste", "vibe", "price", "service", "trust", "adventure", "social")) {
            scores.put(key, 0);
        }
        List<Option> options = questions().stream().flatMap(question -> question.options().stream()).toList();
        for (String optionId : optionIds) {
            options.stream()
                    .filter(option -> option.id().equals(optionId))
                    .findFirst()
                    .ifPresent(option -> option.scores().forEach((key, value) -> scores.merge(key, value, Integer::sum)));
        }
        String topKey = scores.entrySet().stream().max(Comparator.comparingInt(Map.Entry::getValue)).map(Map.Entry::getKey).orElse("taste");
        PersonalityType type = types.stream().filter(candidate -> candidate.primary().equals(topKey)).findFirst().orElse(types.get(0));
        ProfileResult result = new ProfileResult(new PersonalityScores(
                scores.get("taste"),
                scores.get("vibe"),
                scores.get("price"),
                scores.get("service"),
                scores.get("trust"),
                scores.get("adventure"),
                scores.get("social")
        ), type);
        UserAccount user = userAccountRepository.findById(userId).orElseThrow();
        user.applyProfile(result);
        return result;
    }

    public List<String> emptyAnswers() {
        return new ArrayList<>();
    }

    public record Question(String id, String text, List<Option> options) {
    }

    public record Option(String id, String label, Map<String, Integer> scores) {
    }
}
