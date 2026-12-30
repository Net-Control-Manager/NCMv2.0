package com.ncm;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

import com.ncm.app.service.adminaction.AdminActionService;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption.DoNotIncludeTests;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Spec A2.7 AC12: a new endpoint with which a User changes something fails the build until its
 * service records the change of an Admin who acts as the User.
 *
 * <p>Only {@code accessRules.user()} lets such an Admin in. {@code ImpersonationIntegrationTest}
 * tries every other rule, also new ones. A rule in another form is refused here, because nothing
 * would try it. Endpoints without a rule are on the list in {@link EndpointProtectionTest}.
 */
@AnalyzeClasses(packagesOf = NcmApplication.class, importOptions = DoNotIncludeTests.class)
class ImpersonatedChangeRecordTest {

  private static final String USER_RULE = "@accessRules.user()";
  private static final String SINGLE_RULE = "@accessRules\\.\\w+\\(\\)";

  @ArchTest
  static final ArchRule AC12_everyChangeByAUserIsRecordedIfAnAdminMakesIt =
      methods()
          .that()
          .areMetaAnnotatedWith(RequestMapping.class)
          .and()
          .areNotAnnotatedWith(GetMapping.class)
          .should(recordTheChangeOfAnImpersonator())
          .because("an Admin's change must never look like the User's own (spec A2.7 AC12)");

  private static ArchCondition<JavaMethod> recordTheChangeOfAnImpersonator() {
    return new ArchCondition<>("record the change of an Admin who acts as a User") {
      @Override
      public void check(JavaMethod endpoint, ConditionEvents events) {
        List<String> rules = EndpointCalls.accessRulesOf(endpoint);
        boolean isOpenToImpersonators =
            rules.contains(USER_RULE)
                || !rules.stream().allMatch(rule -> rule.matches(SINGLE_RULE));
        if (isOpenToImpersonators && !EndpointCalls.reaches(endpoint, this::recordsTheChange)) {
          events.add(
              SimpleConditionEvent.violated(
                  endpoint, EndpointCalls.nameOf(endpoint) + " doesn't call recordIfImpersonated"));
        }
      }

      private boolean recordsTheChange(JavaMethod method) {
        return method.getOwner().isEquivalentTo(AdminActionService.class)
            && method.getName().equals("recordIfImpersonated");
      }
    };
  }
}
