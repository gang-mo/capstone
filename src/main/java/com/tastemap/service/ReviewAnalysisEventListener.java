package com.tastemap.service;

import com.tastemap.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
class ReviewAnalysisEventListener {

    private final ReviewRepository reviewRepository;
    private final ReviewAnalysisService reviewAnalysisService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void analyzeAfterCommit(ReviewCreatedEvent event) {
        reviewRepository.findById(event.reviewId())
                .ifPresent(reviewAnalysisService::analyzeOnce);
    }
}
