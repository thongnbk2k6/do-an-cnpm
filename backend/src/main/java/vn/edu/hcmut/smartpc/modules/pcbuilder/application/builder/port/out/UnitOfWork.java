package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out;

import java.util.function.Supplier;

public interface UnitOfWork {
    <T> T execute(Supplier<T> action);
    void execute(Runnable action);

    default void afterCommit(Runnable callback) {
        callback.run();
    }
}
