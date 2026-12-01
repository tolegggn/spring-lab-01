package kz.iitu.springlab.lab13;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

interface ExpiringTokenRepository extends JpaRepository<ExpiringToken, Long> {
    @Modifying
    @Transactional
    @Query("delete from ExpiringToken token where token.expiresAt <= :now")
    int purgeExpired(@Param("now") Instant now);
}
