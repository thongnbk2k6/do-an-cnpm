package vn.edu.hcmut.smartpc.modules.pcbuilder.configuration;

import java.time.Clock;
import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildEvaluationUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.ComponentDemandUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.ManageBuildUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.SuggestAlternativesUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.ValidateCartCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.BuildDemandPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.PCBuildRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductCatalogPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.UnitOfWork;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service.AlternativeSuggestionService;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service.BuildEvaluationService;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service.BuildManagementService;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service.CartCompatibilityService;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service.ComponentDemandService;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.CheckCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service.BuildCompletenessEvaluator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service.BuildValidityEvaluator;

// Khai báo Spring Bean cho module Builder.
@Configuration(proxyBeanMethods = false)
public class BuilderConfiguration {

    @Bean
    public BuildCompletenessEvaluator buildCompletenessEvaluator() {
        return new BuildCompletenessEvaluator();
    }

    @Bean
    public BuildValidityEvaluator buildValidityEvaluator() {
        return new BuildValidityEvaluator();
    }

    @Bean
    public BuildEvaluationUseCase buildEvaluationUseCase(ProductCatalogPort catalog,
                                                         CheckCompatibilityUseCase compatibility,
                                                         BuildCompletenessEvaluator completeness,
                                                         BuildValidityEvaluator validity) {
        return new BuildEvaluationService(catalog, compatibility, completeness, validity);
    }

    @Bean
    public ManageBuildUseCase manageBuildUseCase(PCBuildRepository builds,
                                                ProductCatalogPort catalog,
                                                BuildEvaluationUseCase evaluation,
                                                UnitOfWork unitOfWork) {
        return new BuildManagementService(builds, catalog, evaluation, unitOfWork,
                Clock.systemUTC(), UUID::randomUUID);
    }

    @Bean
    public SuggestAlternativesUseCase suggestAlternativesUseCase(PCBuildRepository builds,
                                                                 ProductCatalogPort catalog,
                                                                 CheckCompatibilityUseCase compatibility,
                                                                 BuildCompletenessEvaluator completeness,
                                                                 BuildValidityEvaluator validity) {
        return new AlternativeSuggestionService(builds, catalog, compatibility, completeness, validity);
    }

    @Bean
    public ValidateCartCompatibilityUseCase validateCartCompatibilityUseCase(ProductCatalogPort catalog,
                                                                             CheckCompatibilityUseCase compatibility) {
        return new CartCompatibilityService(catalog, compatibility);
    }

    @Bean
    public ComponentDemandUseCase componentDemandUseCase(BuildDemandPort demand) {
        return new ComponentDemandService(demand);
    }
}
