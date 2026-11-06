package vn.edu.hcmut.smartpc.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static vn.edu.hcmut.smartpc.architecture.ArchitectureSupport.CLASSES;
import static vn.edu.hcmut.smartpc.architecture.ArchitectureSupport.PCBUILDER;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import org.junit.jupiter.api.Test;

class ModuleBoundaryTest {

    @Test
    void public_api_does_not_expose_module_internals() {
        classes().that().resideInAPackage(PCBUILDER + ".api..")
                .should().onlyDependOnClassesThat().resideInAnyPackage("java..", PCBUILDER + ".api..")
                .check(CLASSES);
    }

    @Test
    void other_modules_access_pc_builder_only_through_its_api() {
        DescribedPredicate<JavaClass> pcBuilderInternals = JavaClass.Predicates.resideInAPackage(PCBUILDER + "..")
                .and(DescribedPredicate.not(JavaClass.Predicates.resideInAPackage(PCBUILDER + ".api..")));

        noClasses().that().resideOutsideOfPackage(PCBUILDER + "..")
                .should().dependOnClassesThat(pcBuilderInternals)
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    @Test
    void pc_builder_accesses_catalog_only_through_its_api() {
        noClasses().that().resideInAPackage(PCBUILDER + "..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "vn.edu.hcmut.smartpc.modules.catalog.application..",
                        "vn.edu.hcmut.smartpc.modules.catalog.domain..",
                        "vn.edu.hcmut.smartpc.modules.catalog.adapter..",
                        "vn.edu.hcmut.smartpc.modules.catalog.configuration..")
                .allowEmptyShould(true)
                .check(CLASSES);
    }
}
