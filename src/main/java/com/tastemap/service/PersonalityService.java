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
            new PersonalityType("service_seeker", "서비스 감별사", "친절하고 안정적인 응대가 식사 만족도를 좌우하는 타입입니다.", "service"),
            new PersonalityType("comfort_regular", "안심 단골러", "인증된 리뷰와 안정적인 서비스를 선호하는 타입입니다.", "trust")
    );

    public List<Question> questions() {
        return List.of(
                likertQuestion("q1", "음식의 맛과 완성도가 중요하다", "taste"),
                likertQuestion("q2", "공간과 분위기가 중요하다", "vibe"),
                likertQuestion("q3", "가격 대비 만족도가 중요하다", "price"),
                likertQuestion("q4", "친절하고 안정적인 서비스가 중요하다", "service"),
                likertQuestion("q5", "영수증 인증처럼 검증 가능한 리뷰가 중요하다", "trust")
        );
    }

    private Question likertQuestion(String questionId, String text, String scoreKey) {
        return new Question(questionId, text, List.of(
                new Option(questionId + "_1", "1 · 전혀 중요하지 않다", Map.of(scoreKey, 1)),
                new Option(questionId + "_2", "2 · 중요하지 않은 편이다", Map.of(scoreKey, 2)),
                new Option(questionId + "_3", "3 · 보통이다", Map.of(scoreKey, 3)),
                new Option(questionId + "_4", "4 · 중요한 편이다", Map.of(scoreKey, 4)),
                new Option(questionId + "_5", "5 · 매우 중요하다", Map.of(scoreKey, 5))
        ));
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
        String topKey = scores.entrySet().stream()
                .filter(entry -> List.of("taste", "vibe", "price", "service", "trust").contains(entry.getKey()))
                .max(Comparator.comparingInt(Map.Entry::getValue))
                .map(Map.Entry::getKey)
                .orElse("taste");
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

    public Map<String, Double> preferenceWeights(UserAccount user) {
        Map<String, Integer> raw = new LinkedHashMap<>();
        raw.put("맛", positiveOrNeutral(user == null ? 0 : user.getTasteScore()));
        raw.put("분위기", positiveOrNeutral(user == null ? 0 : user.getVibeScore()));
        raw.put("가성비", positiveOrNeutral(user == null ? 0 : user.getPriceScore()));
        raw.put("서비스", positiveOrNeutral(user == null ? 0 : user.getServiceScore()));
        raw.put("검증도", positiveOrNeutral(user == null ? 0 : user.getTrustScore()));
        double total = raw.values().stream().mapToInt(Integer::intValue).sum();
        Map<String, Double> weights = new LinkedHashMap<>();
        raw.forEach((key, value) -> weights.put(key, value / total));
        return weights;
    }

    private int positiveOrNeutral(int value) {
        return value > 0 ? value : 3;
    }

    public record Question(String id, String text, List<Option> options) {
    }

    public record Option(String id, String label, Map<String, Integer> scores) {
    }
}
