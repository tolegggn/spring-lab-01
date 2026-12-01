package kz.iitu.springlab.lab13;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.Instant;

@Entity
class ExpiringToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Instant expiresAt;

    protected ExpiringToken() {
    }

    ExpiringToken(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }
}
