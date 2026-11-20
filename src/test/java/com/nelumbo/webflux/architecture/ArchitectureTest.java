package com.nelumbo.webflux.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** Guards the hexagonal dependency rule: domain and application never depend on frameworks or adapters. */
@AnalyzeClasses(packages = "com.nelumbo.webflux", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainIsPure = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "io.r2dbc..", "jakarta..", "lombok..", "reactor..",
                    "..application..", "..infrastructure..");

    @ArchTest
    static final ArchRule applicationDoesNotDependOnFrameworksOrAdapters = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "io.r2dbc..", "jakarta..", "lombok..", "..infrastructure..");
}
