package com.xsdq.polaris.console.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import static org.junit.Assert.*;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

import org.junit.Test;
import org.springframework.web.bind.annotation.RestController;

public class ControllerArchitectureTest {
    @Test
    public void controllersEnterBusinessLogicThroughApplicationServices() {
        var controllers =
                new ClassFileImporter()
                        .withImportOption(new ImportOption.DoNotIncludeTests())
                        .importPackages("com.xsdq.polaris.console.controller");
        noClasses()
                .that()
                .areAnnotatedWith(RestController.class)
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "..domain..repository..",
                        "..infrastructure..mapper..",
                        "..infrastructure..repository..",
                        "..application..port..",
                        "..application..contract..",
                        "..application..assembler..")
                .check(controllers);
        for (var controller : controllers) {
            if (!controller.isAnnotatedWith(RestController.class)) continue;
            for (var dependency : controller.getDirectDependenciesFromSelf()) {
                var target = dependency.getTargetClass();
                if (target.getPackageName().startsWith("com.xsdq.polaris.application.")
                        && target.getPackageName().contains(".service")) {
                    assertTrue(
                            dependency.getDescription(),
                            target.getSimpleName().endsWith("AppService"));
                }
            }
        }
    }
}
