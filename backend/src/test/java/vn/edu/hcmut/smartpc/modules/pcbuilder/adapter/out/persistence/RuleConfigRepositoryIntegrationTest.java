package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManagerFactory;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hcmut.smartpc.TestcontainersConfiguration;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.CheckCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleConfigRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleSetCachePort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;

/** Kiểm tra migration, truy vấn JPA và optimistic locking bằng PostgreSQL thật. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class RuleConfigRepositoryIntegrationTest {

    @Autowired
    private RuleConfigRepository repository;

    @Autowired
    private CheckCompatibilityUseCase checkCompatibility;

    @Autowired
    private RuleSetCachePort ruleSetCache;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void listsSeededRuleConfigsInRuleCodeOrder() {
        var configs = repository.findAll();

        assertThat(configs).hasSize(12);
        assertThat(configs).extracting(RuleConfig::ruleCode).isSorted();
        assertThat(configs).allSatisfy(config -> {
            assertThat(config.messageTemplate()).isEqualTo(config.type().defaultMessageTemplate());
            assertThat(config.suggestedAction()).isEqualTo(config.type().defaultSuggestedAction());
        });

        RuleConfig gpuLength = repository.findByRuleCode("GPU_LENGTH").orElseThrow();
        assertThat(gpuLength.messageTemplate())
                .isEqualTo("Card đồ họa dài {gpuLengthMm} mm, vượt giới hạn {caseMaxGpuLengthMm} mm của vỏ máy.");
        assertThat(gpuLength.suggestedAction())
                .isEqualTo("Chọn card đồ họa ngắn hơn hoặc vỏ máy có khoảng trống lớn hơn.");
    }

    @Test
    void incrementsVersionAndRejectsAStaleConfiguration() {
        RuleConfig original = repository.findByRuleCode("CPU_MOTHERBOARD_SOCKET").orElseThrow();
        RuleConfig update = RuleConfig.restore(
                original.id(), original.type(), original.severity(), original.active(),
                parameterValues(original), original.messageTemplate(),
                original.suggestedAction() + " ", original.version(), Instant.now());

        RuleConfig saved = repository.save(update);

        assertThat(saved.version()).isEqualTo(original.version() + 1L);
        assertThatThrownBy(() -> repository.save(update))
                .isInstanceOf(DomainException.class)
                .satisfies(exception -> assertThat(((DomainException) exception).code().name())
                        .isEqualTo(RuleErrorCode.RULE_CONCURRENT_UPDATE.name()));
    }

    @Test
    void checkUsesTheLoadedRuleSetWithoutQueryingTheDatabase() {
        assertThat(ruleSetCache.ready()).isTrue();

        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        checkCompatibility.check(new BuildSnapshot(List.of()));

        assertThat(statistics.getPrepareStatementCount()).isZero();
    }

    private static Map<String, Object> parameterValues(RuleConfig config) {
        Map<String, Object> values = new LinkedHashMap<>();
        config.type().parameterSpecs().forEach(spec -> values.put(spec.key(), config.parameters().get(spec.key())));
        return values;
    }
}
