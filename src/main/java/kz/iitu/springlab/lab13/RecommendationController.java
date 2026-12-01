package kz.iitu.springlab.lab13;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Profile("lab13")
@RestController
@RequestMapping("/api/recommendations")
class RecommendationController {
    private static final Logger log = LoggerFactory.getLogger(RecommendationController.class);
    private final RecommendationService recommendations;

    RecommendationController(RecommendationService recommendations) {
        this.recommendations = recommendations;
    }

    @PostMapping("/{bookId}/refresh")
    @ResponseStatus(HttpStatus.ACCEPTED)
    Map<String, Object> refresh(@PathVariable long bookId) {
        logCaller("async", bookId);
        recommendations.refresh(bookId);
        return Map.of("bookId", bookId, "status", "accepted");
    }

    @PostMapping("/{bookId}/refresh/sync")
    Map<String, Object> sync(@PathVariable long bookId) {
        logCaller("sync", bookId);
        recommendations.refreshSynchronously(bookId);
        return Map.of("bookId", bookId, "status", "completed");
    }

    @PostMapping("/{bookId}/refresh/self")
    Map<String, Object> self(@PathVariable long bookId) {
        logCaller("self", bookId);
        recommendations.refreshViaSelfInvocation(bookId);
        return Map.of("bookId", bookId, "status", "completed");
    }

    private void logCaller(String mode, long bookId) {
        log.info("recommendation caller [{}] for book {} on {}", mode, bookId, Thread.currentThread().getName());
    }
}
