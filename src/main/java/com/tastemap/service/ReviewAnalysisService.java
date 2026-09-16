package com.tastemap.service;

import com.tastemap.config.OpenAiProperties;
import com.tastemap.domain.Review;
import com.tastemap.domain.ReviewAnalysis;
import com.tastemap.repository.ReviewAnalysisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewAnalysisService {

    private final ReviewAnalysisRepository reviewAnalysisRepository;
    private final OpenAiReviewAnalyzer analyzer;
    private final OpenAiProperties properties;

    @Transactional
    public Optional<ReviewAnalysis> analyzeOnce(Review review) {
        if (review.getContent() == null || review.getContent().isBlank()) {
            return Optional.empty();
        }
        Optional<ReviewAnalysis> existing = reviewAnalysisRepository.findById(review.getId());
        if (existing.isPresent()) {
            return existing;
        }
        return analyzer.analyze(review.getContent())
                .map(result -> reviewAnalysisRepository.save(new ReviewAnalysis(
                        review.getId(),
                        properties.getModel(),
                        OpenAiReviewAnalyzer.PROMPT_VERSION,
                        result
                )));
    }

    @Transactional(readOnly = true)
    public Map<String, ReviewAnalysis> byReviews(List<Review> reviews) {
        List<String> reviewIds = reviews.stream().map(Review::getId).toList();
        return reviewAnalysisRepository.findAllById(reviewIds).stream()
                .collect(Collectors.toMap(ReviewAnalysis::getReviewId, Function.identity()));
    }
}
