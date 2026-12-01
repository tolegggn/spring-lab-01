package kz.iitu.springlab.lab13;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

@Component
@Profile("lab13")
class ExpiredTokenPurge {
    private static final Logger log = LoggerFactory.getLogger(ExpiredTokenPurge.class);
    private final ExpiringTokenRepository tokens;

    ExpiredTokenPurge(ExpiringTokenRepository tokens) {
        this.tokens = tokens;
    }

    @Scheduled(initialDelay = 10, fixedDelay = 60, timeUnit = TimeUnit.SECONDS)
    void purge() {
        int deleted = tokens.purgeExpired(Instant.now());
        log.info("expired token purge removed {} row(s) on {}", deleted, Thread.currentThread().getName());
    }
}
