package vn.edu.hcmut.smartpc.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/** Dùng chung việc nạp bytecode và tên package cho các quy tắc kiến trúc. */
final class ArchitectureSupport {

    static final String MODULES = "vn.edu.hcmut.smartpc.modules";
    static final String PCBUILDER = MODULES + ".pcbuilder";
    static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages(MODULES);

    private ArchitectureSupport() {}
}
