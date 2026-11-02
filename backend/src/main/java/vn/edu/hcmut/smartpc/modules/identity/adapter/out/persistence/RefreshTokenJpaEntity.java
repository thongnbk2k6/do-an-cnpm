package vn.edu.hcmut.smartpc.modules.identity.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.identity.domain.RefreshToken;

/** created_at do DB tự điền (DEFAULT now()) nên không map. */
@Entity
@Table(name = "refresh_token")
class RefreshTokenJpaEntity {
    @Id
    private UUID id;
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected RefreshTokenJpaEntity() { }

    RefreshTokenJpaEntity(RefreshToken token) {
        id = token.getId();
        userId = token.getUserId();
        tokenHash = token.getTokenHash();
        expiresAt = token.getExpiresAt();
        revokedAt = token.getRevokedAt();
    }

    RefreshToken toDomain() {
        return new RefreshToken(id, userId, tokenHash, expiresAt, revokedAt);
    }
}
