package kz.iitu.springlab.lab13;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

@Service
@Profile("lab13")
public class RecommendationService {
    private static final Logger log = LoggerFactory.getLogger(RecommendationService.class);

    @Async
    public CompletableFuture<Void> refresh(long bookId) {
        refreshSynchronously(bookId);
        return CompletableFuture.completedFuture(null);
    }

    public void refreshSynchronously(long bookId) {
        log.info("recommendation refresh started for book {} on {}", bookId, Thread.currentThread().getName());
        try {
            Thread.sleep(Duration.ofSeconds(2));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Recommendation refresh interrupted", e);
        }
        log.info("recommendation refresh completed for book {} on {}", bookId, Thread.currentThread().getName());
    }

    public void refreshViaSelfInvocation(long bookId) {
        refresh(bookId).join();
    }
}
