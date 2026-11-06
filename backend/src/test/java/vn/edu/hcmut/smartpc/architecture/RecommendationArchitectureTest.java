package vn.edu.hcmut.smartpc.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static vn.edu.hcmut.smartpc.architecture.ArchitectureSupport.CLASSES;

import org.junit.jupiter.api.Test;

class RecommendationArchitectureTest {
    private static final String MODULE = "vn.edu.hcmut.smartpc.modules.recommendation";

    @Test
    void domainOnlyDependsOnTheJdkAndItsOwnDomain() {
        classes().that().resideInAPackage(MODULE + ".domain..")
                .should().onlyDependOnClassesThat().resideInAnyPackage("java..", MODULE + ".domain..").check(CLASSES);
    }

    @Test
    void applicationIsIndependentOfFrameworksAndAdapters() {
        classes().that().resideInAPackage(MODULE + ".application..")
                .should().onlyDependOnClassesThat().resideInAnyPackage("java..", MODULE + ".application..",
                        MODULE + ".domain..").check(CLASSES);
    }

    @Test
    void gatewaysUseOnlyPublicModuleApis() {
        noClasses().that().resideInAPackage(MODULE + "..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "vn.edu.hcmut.smartpc.modules.catalog.domain..",
                        "vn.edu.hcmut.smartpc.modules.catalog.application..",
                        "vn.edu.hcmut.smartpc.modules.catalog.adapter..",
                        "vn.edu.hcmut.smartpc.modules.pcbuilder.domain..",
                        "vn.edu.hcmut.smartpc.modules.pcbuilder.application..",
                        "vn.edu.hcmut.smartpc.modules.pcbuilder.adapter..").check(CLASSES);
    }

    @Test
    void webDoesNotBypassInboundUseCases() {
        noClasses().that().resideInAPackage(MODULE + ".adapter.inbound.web..")
                .should().dependOnClassesThat().resideInAnyPackage(MODULE + ".application.port.out..",
                        MODULE + ".adapter.out..").check(CLASSES);
    }
}
