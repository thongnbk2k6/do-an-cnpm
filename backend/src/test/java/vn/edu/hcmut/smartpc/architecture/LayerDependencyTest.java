package vn.edu.hcmut.smartpc.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static vn.edu.hcmut.smartpc.architecture.ArchitectureSupport.CLASSES;
import static vn.edu.hcmut.smartpc.architecture.ArchitectureSupport.PCBUILDER;

import com.tngtech.archunit.core.domain.JavaClass;
import org.junit.jupiter.api.Test;

class LayerDependencyTest {

    @Test
    void domain_depends_only_on_the_jdk_and_its_own_domain() {
        classes().that().resideInAPackage(PCBUILDER + ".domain..")
                .should().onlyDependOnClassesThat().resideInAnyPackage("java..", PCBUILDER + ".domain..")
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    @Test
    void application_does_not_depend_on_frameworks_or_outer_layers() {
        noClasses().that().resideInAPackage(PCBUILDER + ".application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..", "jakarta..", "javax..", "com.fasterxml..", "tools.jackson..",
                        "org.hibernate..", PCBUILDER + ".adapter..", PCBUILDER + ".configuration..")
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    @Test
    void inbound_web_does_not_call_outbound_ports_or_adapters_directly() {
        noClasses().that().resideInAPackage(PCBUILDER + ".adapter.inbound.web..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        PCBUILDER + ".application..port.out..", PCBUILDER + ".adapter.out..",
                        PCBUILDER + ".adapter.out.persistence.repository..",
                        PCBUILDER + ".adapter.out.persistence.entity..")
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    @Test
    void outbound_adapters_do_not_depend_on_inbound_adapters_or_inbound_ports() {
        noClasses().that().resideInAPackage(PCBUILDER + ".adapter.out..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        PCBUILDER + ".adapter.inbound..", PCBUILDER + ".application..port.in..")
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    @Test
    void module_gateways_implement_an_application_outbound_port() {
        classes().that().resideInAPackage(PCBUILDER + ".adapter.out.module..")
                .and().haveSimpleNameEndingWith("Gateway")
                .should().implement(JavaClass.Predicates.resideInAPackage(
                        PCBUILDER + ".application..port.out.."))
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    @Test
    void persistence_adapters_implement_an_application_outbound_port() {
        classes().that().resideInAPackage(PCBUILDER + ".adapter.out.persistence..")
                .and().haveSimpleNameEndingWith("RepositoryImpl")
                .should().implement(JavaClass.Predicates.resideInAPackage(
                        PCBUILDER + ".application..port.out.."))
                .allowEmptyShould(true)
                .check(CLASSES);
    }
}
