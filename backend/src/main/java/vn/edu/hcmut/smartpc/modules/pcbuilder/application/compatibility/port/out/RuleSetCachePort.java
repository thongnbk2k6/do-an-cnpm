package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleSet;

/**
 * Cung cấp bộ rule đang hiệu lực cho engine.
 */
public interface RuleSetCachePort {

    RuleSet current();

    void refresh();

    boolean ready();

    default void reload() {
        refresh();
    }
}
