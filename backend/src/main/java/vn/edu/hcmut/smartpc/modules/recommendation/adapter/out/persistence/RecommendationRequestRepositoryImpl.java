package vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.persistence;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.RecommendationRequestRepository;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationRequest;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationStatus;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationErrorCode;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.DomainException;

@Component
public class RecommendationRequestRepositoryImpl implements RecommendationRequestRepository {

    private final RecommendationRequestJpaRepository jpa;
    private final RecommendationJsonCodec codec;

    public RecommendationRequestRepositoryImpl(RecommendationRequestJpaRepository jpa,
                                               RecommendationJsonCodec codec) {
        this.jpa = Objects.requireNonNull(jpa, "jpa");
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    @Override
    public Optional<RecommendationRequest> findById(UUID id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public RecommendationRequest insert(RecommendationRequest request) {
        RecommendationRequestJpaEntity entity = new RecommendationRequestJpaEntity();
        entity.setId(request.id());
        entity.setCustomerId(request.customerId());
        entity.setGuestTokenHash(request.guestTokenHash());
        entity.setPrompt(request.prompt());
        entity.setConstraints(request.constraints() == null ? null : codec.writeConstraints(request.constraints()));
        entity.setStatus(request.status().name());
        entity.setCreatedAt(request.createdAt());
        entity.setUpdatedAt(request.updatedAt());
        return toDomain(jpa.saveAndFlush(entity));
    }

    @Override
    public RecommendationRequest save(RecommendationRequest request) {
        Objects.requireNonNull(request, "request");
        try {
            Optional<RecommendationRequestJpaEntity> existing = jpa.findById(request.id());
            RecommendationRequestJpaEntity entity;
            if (existing.isEmpty()) {
                throw conflict();
            }
            entity = existing.get();
            if (!Long.valueOf(request.version()).equals(entity.getVersion())) {
                throw conflict();
            }
            entity.setCustomerId(request.customerId());
            entity.setGuestTokenHash(request.guestTokenHash());
            entity.setPrompt(request.prompt());
            entity.setConstraints(request.constraints() == null ? null : codec.writeConstraints(request.constraints()));
            entity.setStatus(request.status().name());
            entity.setResult(request.result() == null ? null : codec.writeResult(request.result()));
            entity.setUpdatedAt(request.updatedAt());
            return toDomain(jpa.saveAndFlush(entity));
        } catch (OptimisticLockingFailureException ex) {
            throw conflict();
        }
    }

    private RecommendationRequest toDomain(RecommendationRequestJpaEntity entity) {
        return new RecommendationRequest(
                entity.getId(),
                entity.getCustomerId(),
                entity.getGuestTokenHash(),
                entity.getPrompt(),
                entity.getConstraints() == null ? null : codec.readConstraints(entity.getConstraints()),
                RecommendationStatus.valueOf(entity.getStatus()),
                entity.getResult() == null ? null : codec.readResult(entity.getResult()),
                entity.getVersion() == null ? 0L : entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    private static DomainException conflict() {
        return new DomainException(RecommendationErrorCode.CONCURRENT_UPDATE,
                "The recommendation request was updated by another operation. Reload and try again.",
                Map.of("reason", "OPTIMISTIC_LOCK"));
    }
}
