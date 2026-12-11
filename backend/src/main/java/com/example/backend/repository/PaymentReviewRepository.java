package com.example.backend.repository;

import com.example.backend.dto.order.PaymentReviewResponse;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Bảng payment_reviews: thanh toán SePay không áp dụng tự động được, chờ nhân viên xử lý. */
@Repository
public class PaymentReviewRepository {
    private static final String SELECT = """
            select r.id, r.payment_id, p.order_id, r.reason, r.observation_ref, r.observed_amount_vnd,
                   p.amount as payment_amount, p.status as payment_status, o.status as order_status,
                   o.recipient_name, o.phone,
                   (select rf.status from payments rf where rf.original_payment_id = p.id and rf.type = 'REFUND') as refund_status,
                   r.created_at, r.resolution, r.resolution_ref, r.resolved_at
            from payment_reviews r
            join payments p on p.id = r.payment_id
            join customer_orders o on o.id = p.order_id
            """;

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

    /** open = true: chưa xử lý; false: đã xử lý; null: tất cả. Mới nhất trước. */
    public List<PaymentReviewResponse> find(Boolean open, int page, int size) {
        return jdbc.query(SELECT + where(open) + " order by r.created_at desc, r.id limit ? offset ?",
                PaymentReviewRepository::map, size, (long) page * size);
    }

    public long count(Boolean open) {
        Long total = jdbc.queryForObject("select count(*) from payment_reviews r" + where(open), Long.class);
        return total == null ? 0 : total;
    }

    public Optional<PaymentReviewResponse> find(UUID id) {
        return jdbc.query(SELECT + " where r.id = ?", PaymentReviewRepository::map, id).stream().findFirst();
    }

    /** Khóa dòng review để hai nhân viên không xử lý cùng lúc; trả về payment_id nếu còn mở. */
    public Optional<UUID> lockOpen(UUID id) {
        return jdbc.query("select payment_id from payment_reviews where id = ? and resolved_at is null for update",
                (rs, n) -> rs.getObject(1, UUID.class), id).stream().findFirst();
    }

    public boolean existsByRef(String reference) {
        Boolean found = jdbc.queryForObject(
                "select exists(select 1 from payment_reviews where resolution = 'REFUNDED' and resolution_ref = ?)",
                Boolean.class, reference);
        return Boolean.TRUE.equals(found);
    }

    public void markResolved(UUID id, String resolution, String reference, UUID staffUserId, Instant now) {
        jdbc.update("""
                update payment_reviews
                set resolution = ?, resolution_ref = ?, resolved_by = ?, resolved_at = ?
                where id = ? and resolved_at is null
                """, resolution, reference, staffUserId, Timestamp.from(now), id);
    }

    private static String where(Boolean open) {
        if (open == null) return "";
        return open ? " where r.resolved_at is null" : " where r.resolved_at is not null";
    }

    private static PaymentReviewResponse map(ResultSet rs, int row) throws SQLException {
        long observedValue = rs.getLong("observed_amount_vnd");
        Long observed = rs.wasNull() ? null : observedValue;
        return new PaymentReviewResponse(
                rs.getObject("id", UUID.class), rs.getObject("payment_id", UUID.class),
                rs.getObject("order_id", UUID.class), rs.getString("reason"), rs.getString("observation_ref"),
                observed, rs.getLong("payment_amount"), rs.getString("payment_status"),
                rs.getString("order_status"), rs.getString("recipient_name"), rs.getString("phone"),
                rs.getString("refund_status"), instant(rs, "created_at"), rs.getString("resolution"),
                rs.getString("resolution_ref"), instant(rs, "resolved_at"));
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }
}
