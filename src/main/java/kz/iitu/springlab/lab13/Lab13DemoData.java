package kz.iitu.springlab.lab13;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.time.Instant;
import java.util.List;

@Configuration
@Profile("lab13")
class Lab13DemoData {
    @Bean
    ApplicationRunner seedCatalogue(BookRepository books, ExpiringTokenRepository tokens) {
        return args -> {
            books.save(new Book("Spring in Action"));
            Instant now = Instant.now();
            tokens.saveAll(List.of(new ExpiringToken(now.minusSeconds(60)), new ExpiringToken(now.plusSeconds(3600))));
        };
    }
}
