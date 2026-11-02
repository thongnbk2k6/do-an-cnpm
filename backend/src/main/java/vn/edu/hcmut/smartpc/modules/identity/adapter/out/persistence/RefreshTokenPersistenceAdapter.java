package vn.edu.hcmut.smartpc.modules.identity.adapter.out.persistence;

import java.util.Optional;
import org.springframework.stereotype.Component;
import vn.edu.hcmut.smartpc.modules.identity.application.port.out.RefreshTokenRepository;
import vn.edu.hcmut.smartpc.modules.identity.domain.RefreshToken;

@Component
class RefreshTokenPersistenceAdapter implements RefreshTokenRepository {
    private final SpringDataRefreshTokenRepository repository;

    RefreshTokenPersistenceAdapter(SpringDataRefreshTokenRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(RefreshToken token) {
        repository.save(new RefreshTokenJpaEntity(token));
    }

    @Override
    public Optional<RefreshToken> findByTokenHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(RefreshTokenJpaEntity::toDomain);
    }
}
