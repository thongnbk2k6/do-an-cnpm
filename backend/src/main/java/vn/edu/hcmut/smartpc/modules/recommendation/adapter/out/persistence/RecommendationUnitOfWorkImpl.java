package vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.persistence;

import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.UnitOfWork;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationErrorCode;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.DomainException;

@Component
public class RecommendationUnitOfWorkImpl implements UnitOfWork {

    private final TransactionTemplate template;

    public RecommendationUnitOfWorkImpl(PlatformTransactionManager transactionManager) {
        this.template = new TransactionTemplate(Objects.requireNonNull(transactionManager, "transactionManager"));
    }

    @Override
    public <T> T execute(Supplier<T> action) {
        Objects.requireNonNull(action, "action");
        try {
            return template.execute(status -> action.get());
        } catch (OptimisticLockingFailureException ex) {
            throw new DomainException(RecommendationErrorCode.CONCURRENT_UPDATE,
                    "The recommendation request was updated by another operation. Reload and try again.",
                    Map.of("reason", "OPTIMISTIC_LOCK"));
        }
    }

    @Override
    public void execute(Runnable action) {
        Objects.requireNonNull(action, "action");
        execute(() -> {
            action.run();
            return null;
        });
    }

    @Override
    public void afterCommit(Runnable action) {
        Objects.requireNonNull(action, "action");
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("afterCommit requires an active transaction");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }
}
