package com.ncm;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleNameEndingWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption.DoNotIncludeTests;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.stereotype.Service;

/**
 * Enforces ARCHITECTURE §4: one layered package tree under {@code com.ncm.app}, one package per
 * layer.
 */
@AnalyzeClasses(packagesOf = NcmApplication.class, importOptions = DoNotIncludeTests.class)
class ArchitectureTest {

  private static final String APP = NcmApplication.class.getPackageName() + ".app";
  private static final String CONTROLLER = APP + ".controller..";
  private static final String SERVICE = APP + ".service..";
  private static final String DAO = APP + ".dao..";
  private static final String MODEL = APP + ".model..";
  private static final String DTO = APP + ".dto..";
  private static final String TASK = APP + ".task..";
  private static final String UTIL = APP + ".util..";
  private static final String CONFIG = APP + ".config..";
  private static final String EXCEPTION = APP + ".exception..";

  private static final DescribedPredicate<JavaClass> REQUESTS_AND_RESPONSES =
      simpleNameEndingWith("Request").or(simpleNameEndingWith("Response"));

  @ArchTest
  static final ArchRule AC1_layersDependOnlyOnAllowedLayers =
      layeredArchitecture()
          .consideringOnlyDependenciesInLayers()
          .withOptionalLayers(true)
          .layer("Controller")
          .definedBy(CONTROLLER)
          .layer("Service")
          .definedBy(SERVICE)
          .layer("Dao")
          .definedBy(DAO)
          .layer("Model")
          .definedBy(MODEL)
          .layer("Dto")
          .definedBy(DTO)
          .layer("Task")
          .definedBy(TASK)
          .layer("Util")
          .definedBy(UTIL)
          .layer("Config")
          .definedBy(CONFIG)
          .layer("Exception")
          .definedBy(EXCEPTION)
          .whereLayer("Controller")
          .mayNotBeAccessedByAnyLayer()
          .whereLayer("Task")
          .mayNotBeAccessedByAnyLayer()
          .whereLayer("Service")
          .mayOnlyBeAccessedByLayers("Controller", "Task")
          .whereLayer("Dao")
          .mayOnlyBeAccessedByLayers("Service")
          .whereLayer("Model")
          .mayOnlyBeAccessedByLayers("Service", "Dao")
          .whereLayer("Dto")
          .mayOnlyBeAccessedByLayers("Controller", "Service", "Task")
          .whereLayer("Config")
          .mayOnlyBeAccessedByLayers("Service", "Dao")
          .because("each layer has one job and calls only the layers below it (ARCHITECTURE §4.2)");

  @ArchTest
  static final ArchRule AC1_utilAndExceptionDependOnNoOtherLayer =
      noClasses()
          .that()
          .resideInAnyPackage(UTIL, EXCEPTION)
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(CONTROLLER, SERVICE, DAO, MODEL, DTO, TASK, CONFIG)
          .because("every layer may use util and exception (ARCHITECTURE §4.4)");

  @ArchTest
  static final ArchRule AC1_everyClassIsInALayer =
      classes()
          .that()
          .doNotHaveFullyQualifiedName(NcmApplication.class.getName())
          .should()
          .resideInAnyPackage(CONTROLLER, SERVICE, DAO, MODEL, DTO, TASK, UTIL, CONFIG, EXCEPTION)
          .because("all backend code lives in the layered tree (ARCHITECTURE §4.1)");

  @ArchTest
  static final ArchRule AC1_controllersAreInTheControllerLayer =
      classes()
          .that()
          .areMetaAnnotatedWith(Controller.class)
          .should()
          .resideInAPackage(CONTROLLER)
          .because("REST controllers live in app.controller (ARCHITECTURE §4.1)");

  @ArchTest
  static final ArchRule AC1_servicesAreInTheServiceLayer =
      classes()
          .that()
          .areAnnotatedWith(Service.class)
          .should()
          .resideInAPackage(SERVICE)
          .because("services live in app.service (ARCHITECTURE §4.1)");

  @ArchTest
  static final ArchRule AC1_repositoriesAreInTheDaoLayer =
      classes()
          .that()
          .haveSimpleNameEndingWith("Repository")
          .should()
          .resideInAPackage(DAO)
          .because("database access lives in app.dao (ARCHITECTURE §4.1)");

  @ArchTest
  static final ArchRule AC1_entitiesAreInTheModelLayer =
      classes()
          .that()
          .areAnnotatedWith("jakarta.persistence.Entity")
          .should()
          .resideInAPackage(MODEL)
          .because("domain model classes live in app.model (ARCHITECTURE §4.1)");

  @ArchTest
  static final ArchRule AC1_scheduledJobsAreInTheTaskLayer =
      methods()
          .that()
          .areAnnotatedWith("org.springframework.scheduling.annotation.Scheduled")
          .should()
          .beDeclaredInClassesThat()
          .resideInAPackage(TASK)
          .because("scheduled jobs live in app.task (ARCHITECTURE §4.1, §12)");

  // Only public classes: a package-private mapper may return entities (ARCHITECTURE §4.2), and
  // nothing outside its package can call it.
  @ArchTest
  static final ArchRule AC1_servicesNeverReturnModelClasses =
      methods()
          .that()
          .areDeclaredInClassesThat()
          .resideInAPackage(SERVICE)
          .and()
          .areDeclaredInClassesThat()
          .arePublic()
          .and()
          .arePublic()
          .should(notReturnAnything(MODEL))
          .because("services return DTOs, never entities (ARCHITECTURE §4.2, §4.6)");

  @ArchTest
  static final ArchRule AC2_controllersDoNotDependOnRepositories =
      noClasses()
          .that()
          .resideInAPackage(CONTROLLER)
          .should()
          .dependOnClassesThat()
          .haveSimpleNameEndingWith("Repository")
          .because("controllers call services, never repositories (ARCHITECTURE §4.2)");

  @ArchTest
  static final ArchRule AC3_noFieldInjection =
      NO_CLASSES_SHOULD_USE_FIELD_INJECTION.because(
          "only constructor injection is allowed (ARCHITECTURE §4.5)");

  @ArchTest
  static final ArchRule noAutowiredMethods =
      noMethods()
          .should()
          .beAnnotatedWith(Autowired.class)
          .because("only constructor injection is allowed (ARCHITECTURE §4.5)");

  @ArchTest
  static final ArchRule requestsAndResponsesAreRecordsInDtoPackages =
      classes()
          .that(REQUESTS_AND_RESPONSES)
          .should()
          .beRecords()
          .andShould()
          .resideInAPackage(DTO)
          .because("DTOs are records in app.dto (ARCHITECTURE §4.1, §4.6)");

  @ArchTest
  static final ArchRule A23_AC2_formatChecksAreInTheValidatorsPackage =
      classes()
          .that()
          .haveSimpleNameEndingWith("Validator")
          .should()
          .resideInAPackage(APP + ".util.validators")
          .because("format checks live in util/validators (ARCHITECTURE §4.1, spec A2.3 AC2)");

  // Lombok ignores its superBuilder.flagUsage setting, so this detects the class it generates.
  @ArchTest
  static final ArchRule noLombokSuperBuilder =
      noClasses()
          .should()
          .haveSimpleNameEndingWith("BuilderImpl")
          .because("@SuperBuilder is not an allowed Lombok annotation (ARCHITECTURE §4.7)");

  /** Also looks inside generic return types, so {@code List<Entity>} is caught too. */
  private static ArchCondition<JavaMethod> notReturnAnything(String packageIdentifier) {
    DescribedPredicate<JavaClass> forbidden = resideInAPackage(packageIdentifier);
    return new ArchCondition<>("not return classes in " + packageIdentifier) {
      @Override
      public void check(JavaMethod method, ConditionEvents events) {
        method.getReturnType().getAllInvolvedRawTypes().stream()
            .filter(forbidden)
            .map(type ->
                SimpleConditionEvent.violated(
                    method, method.getFullName() + " returns " + type.getName()))
            .forEach(events::add);
      }
    };
  }
}
