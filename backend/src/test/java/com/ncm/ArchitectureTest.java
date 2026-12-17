package com.ncm;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleNameEndingWith;
import static com.tngtech.archunit.core.domain.properties.CanBeAnnotated.Predicates.annotatedWith;
import static com.tngtech.archunit.core.domain.properties.CanBeAnnotated.Predicates.metaAnnotatedWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption.DoNotIncludeTests;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.function.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;

/** Enforces ARCHITECTURE §4. A feature is the first package below {@code com.ncm}. */
@AnalyzeClasses(packagesOf = NcmApplication.class, importOptions = DoNotIncludeTests.class)
class ArchitectureTest {

  private static final String ROOT_PACKAGE = NcmApplication.class.getPackageName();

  private static final DescribedPredicate<JavaClass> NCM_CLASSES =
      resideInAPackage(ROOT_PACKAGE + "..");
  private static final DescribedPredicate<JavaClass> COMMON =
      resideInAPackage(ROOT_PACKAGE + ".common..");
  private static final DescribedPredicate<JavaClass> CONTROLLERS =
      metaAnnotatedWith(Controller.class).forSubtype();
  private static final DescribedPredicate<JavaClass> REPOSITORIES =
      simpleNameEndingWith("Repository");
  private static final DescribedPredicate<JavaClass> ENTITIES =
      annotatedWith("jakarta.persistence.Entity").forSubtype();
  private static final DescribedPredicate<JavaClass> SERVICES_AND_DTOS =
      simpleNameEndingWith("Service").or(resideInAPackage("..dto.."));
  private static final DescribedPredicate<JavaClass> REQUESTS_AND_RESPONSES =
      simpleNameEndingWith("Request").or(simpleNameEndingWith("Response"));

  @ArchTest
  static final ArchRule AC2_controllersDoNotDependOnRepositories =
      noClasses()
          .that(CONTROLLERS)
          .should()
          .dependOnClassesThat(REPOSITORIES)
          .because("controllers call services, never repositories (ARCHITECTURE §4.2)")
          .allowEmptyShould(true);

  @ArchTest
  static final ArchRule AC3_noFieldInjection =
      NO_CLASSES_SHOULD_USE_FIELD_INJECTION
          .because("only constructor injection is allowed (ARCHITECTURE §4.5)")
          .allowEmptyShould(true);

  @ArchTest
  static final ArchRule noAutowiredMethods =
      noMethods()
          .should()
          .beAnnotatedWith(Autowired.class)
          .because("only constructor injection is allowed (ARCHITECTURE §4.5)");

  @ArchTest
  static final ArchRule controllersDependOnlyOnOwnServicesAndDtos =
      classes()
          .that(CONTROLLERS)
          .should(onlyDependOnOwnServicesAndDtos())
          .because("other features are reached through services (ARCHITECTURE §4.4)")
          .allowEmptyShould(true);

  @ArchTest
  static final ArchRule repositoriesStayInsideTheirFeature =
      classes()
          .should(notDependOnOtherFeatures("repositories", REPOSITORIES))
          .because("features call each other's services (ARCHITECTURE §4.4)");

  @ArchTest
  static final ArchRule entitiesStayInsideTheirFeature =
      classes()
          .should(notDependOnOtherFeatures("entities", ENTITIES))
          .because("nothing outside a feature touches its entities (ARCHITECTURE §4.4)");

  @ArchTest
  static final ArchRule featuresAreFreeOfCycles =
      slices()
          .matching(ROOT_PACKAGE + ".(*)..")
          .should()
          .beFreeOfCycles()
          .because("feature packages must not depend on each other in a loop (ARCHITECTURE §4.4)")
          .allowEmptyShould(true);

  @ArchTest
  static final ArchRule commonDependsOnNoFeature =
      noClasses()
          .that(COMMON)
          .should()
          .dependOnClassesThat(NCM_CLASSES.and(not(COMMON)))
          .because("common is shared by every feature (ARCHITECTURE §4.4)")
          .allowEmptyShould(true);

  @ArchTest
  static final ArchRule requestsAndResponsesAreRecordsInDtoPackages =
      classes()
          .that(REQUESTS_AND_RESPONSES)
          .should()
          .beRecords()
          .andShould()
          .resideInAPackage("..dto..")
          .because("DTOs are records in the feature's dto package (ARCHITECTURE §4.1, §4.6)")
          .allowEmptyShould(true);

  // Lombok ignores its superBuilder.flagUsage setting, so this detects the class it generates.
  @ArchTest
  static final ArchRule noLombokSuperBuilder =
      noClasses()
          .should()
          .haveSimpleNameEndingWith("BuilderImpl")
          .because("@SuperBuilder is not an allowed Lombok annotation (ARCHITECTURE §4.7)");

  private static ArchCondition<JavaClass> onlyDependOnOwnServicesAndDtos() {
    return haveNoDependency(
        "only depend on their own feature's services and DTOs",
        dependency ->
            NCM_CLASSES.test(targetOf(dependency))
                && !(isWithinOneFeature(dependency)
                    && SERVICES_AND_DTOS.test(targetOf(dependency))));
  }

  private static ArchCondition<JavaClass> notDependOnOtherFeatures(
      String description, DescribedPredicate<JavaClass> targets) {
    return haveNoDependency(
        "not depend on other features' " + description,
        dependency ->
            NCM_CLASSES.and(targets).test(targetOf(dependency)) && !isWithinOneFeature(dependency));
  }

  private static ArchCondition<JavaClass> haveNoDependency(
      String description, Predicate<Dependency> forbidden) {
    return new ArchCondition<>(description) {
      @Override
      public void check(JavaClass origin, ConditionEvents events) {
        origin.getDirectDependenciesFromSelf().stream()
            .filter(forbidden)
            .map(dependency -> SimpleConditionEvent.violated(origin, dependency.getDescription()))
            .forEach(events::add);
      }
    };
  }

  private static boolean isWithinOneFeature(Dependency dependency) {
    return featureOf(dependency.getOriginClass()).equals(featureOf(targetOf(dependency)));
  }

  private static JavaClass targetOf(Dependency dependency) {
    return dependency.getTargetClass().getBaseComponentType();
  }

  private static String featureOf(JavaClass javaClass) {
    String pathBelowRoot = javaClass.getPackageName().substring(ROOT_PACKAGE.length());
    return pathBelowRoot.isEmpty() ? "" : pathBelowRoot.split("\\.")[1];
  }
}
