package vn.edu.hcmut.smartpc.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static vn.edu.hcmut.smartpc.architecture.ArchitectureSupport.CLASSES;
import static vn.edu.hcmut.smartpc.architecture.ArchitectureSupport.PCBUILDER;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import org.junit.jupiter.api.Test;

class ModuleBoundaryTest {

    @Test
    void other_modules_access_pc_builder_only_through_its_api() {
        DescribedPredicate<JavaClass> pcBuilderInternals = JavaClass.Predicates.resideInAPackage(PCBUILDER + "..")
                .and(DescribedPredicate.not(JavaClass.Predicates.resideInAPackage(PCBUILDER + ".api..")));

        noClasses().that().resideOutsideOfPackage(PCBUILDER + "..")
                .should().dependOnClassesThat(pcBuilderInternals)
                .allowEmptyShould(true)
                .check(CLASSES);
    }
}
