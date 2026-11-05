package vn.edu.hcmut.smartpc.modules.pcbuilder.configuration.startup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.SpecCatalogPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.compatibility.support.CompatibilityFixtures;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

class SpecKeyCatalogValidatorTest {

    @Test
    void reportsNoWarningsWhenCatalogContainsAllUsedKeys() {
        Map<ProductCategory, Set<String>> usedKeys = new EnumMap<>(ProductCategory.class);
        CompatibilityFixtures.rules().forEach(rule -> rule.usedSpecKeysByCategory().forEach(
                (category, keys) -> usedKeys.computeIfAbsent(category, ignored -> new HashSet<>()).addAll(keys)));
        SpecCatalogPort catalog = category -> usedKeys.getOrDefault(category, Set.of());
        SpecKeyCatalogValidator validator = new SpecKeyCatalogValidator(
                CompatibilityFixtures.registry(), Optional.of(catalog), true);

        validator.validate(CompatibilityFixtures.configs());

        assertThat(validator.warnings()).isEmpty();
    }

    @Test
    void warnsWhenAnEnabledRuleUsesAnUndefinedKey() {
        SpecCatalogPort catalog = category -> Set.of();
        SpecKeyCatalogValidator validator = new SpecKeyCatalogValidator(
                CompatibilityFixtures.registry(), Optional.of(catalog), false);

        validator.validate(CompatibilityFixtures.configs());

        assertThat(validator.warnings()).isNotEmpty();
    }

    @Test
    void failsStartupWhenStrictModeFindsUndefinedKeys() {
        SpecCatalogPort catalog = category -> Set.of();
        SpecKeyCatalogValidator validator = new SpecKeyCatalogValidator(
                CompatibilityFixtures.registry(), Optional.of(catalog), true);

        assertThatThrownBy(() -> validator.validate(CompatibilityFixtures.configs()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Startup blocked");
    }

    @Test
    void detectsAKeyDefinedForTheWrongCategory() {
        SpecCatalogPort catalog = category -> category == ProductCategory.CASE
                ? Set.of("socket")
                : Set.of();
        SpecKeyCatalogValidator validator = new SpecKeyCatalogValidator(
                CompatibilityFixtures.registry(), Optional.of(catalog), false);

        validator.validate(CompatibilityFixtures.configs());

        assertThat(validator.warnings()).anyMatch(warning -> warning.contains("socket")
                && warning.contains("CPU"));
    }

    @Test
    void warnsWhenCatalogApiIsNotAvailableInNonStrictMode() {
        SpecKeyCatalogValidator validator = new SpecKeyCatalogValidator(
                CompatibilityFixtures.registry(), Optional.empty(), false);

        validator.validate(CompatibilityFixtures.configs());

        assertThat(validator.warnings()).anyMatch(warning -> warning.contains("API is unavailable"));
    }
}
