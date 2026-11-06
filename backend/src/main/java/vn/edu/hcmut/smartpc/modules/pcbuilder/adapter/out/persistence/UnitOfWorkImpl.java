package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence;

import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.UnitOfWork;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;

@Component
public class UnitOfWorkImpl implements UnitOfWork {

    private final TransactionTemplate transaction;

    public UnitOfWorkImpl(PlatformTransactionManager transactionManager) {
        this.transaction = new TransactionTemplate(Objects.requireNonNull(transactionManager, "transactionManager"));
    }

    @Override
    public <T> T execute(Supplier<T> action) {
        Objects.requireNonNull(action, "action");
        try {
            return transaction.execute(status -> action.get());
        } catch (OptimisticLockingFailureException exception) {
            throw new DomainException(BuildErrorCode.CONCURRENT_UPDATE,
                    "Cấu hình máy tính đã thay đổi trong lúc xử lý yêu cầu. Vui lòng tải lại và thử lại.",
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
    public void afterCommit(Runnable callback) {
        Objects.requireNonNull(callback, "callback");
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    callback.run();
                }
            });
        } else {
            callback.run();
        }
    }
}
