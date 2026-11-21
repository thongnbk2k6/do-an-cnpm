package com.example.backend.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PaymentReviewRepository {
    private final JdbcTemplate jdbc;

    public PaymentReviewRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean insertIfAbsent(UUID paymentId, String reason, String observationRef, Long amount, Instant now) {
        return jdbc.update("""
                insert into payment_reviews (id, payment_id, reason, observation_ref, observed_amount_vnd, created_at)
                values (?, ?, ?, ?, ?, ?)
                on conflict (payment_id, reason, observation_ref) do nothing
                """, UUID.randomUUID(), paymentId, reason, observationRef, amount, Timestamp.from(now)) == 1;
    }
}
