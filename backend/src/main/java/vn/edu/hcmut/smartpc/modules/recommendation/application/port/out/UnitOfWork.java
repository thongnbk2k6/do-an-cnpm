package vn.edu.hcmut.smartpc.modules.recommendation.application.port.out;

import java.util.function.Supplier;

public interface UnitOfWork {

    <T> T execute(Supplier<T> action);

    void execute(Runnable action);

    void afterCommit(Runnable action);
}
