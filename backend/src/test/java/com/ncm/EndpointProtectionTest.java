package com.ncm;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption.DoNotIncludeTests;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.Set;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Spec A2.1 AC7: a new endpoint fails the build until its service method checks who is calling, or
 * until it is added here on purpose.
 */
@AnalyzeClasses(packagesOf = NcmApplication.class, importOptions = DoNotIncludeTests.class)
class EndpointProtectionTest {

  /** Endpoints anyone may call. */
  private static final Set<String> PUBLIC_ENDPOINTS =
      Set.of(
          "AdminInvitationController.acceptAdminInvitation",
          "PasswordResetController.completePasswordReset",
          "PasswordResetController.requestAdminResetLink",
          "PasswordResetController.requestUserResetLink",
          "SessionController.getSession",
          "SignUpController.completeSignUp",
          "SignUpController.requestSignUpLink",
          "StationController.signInStation",
          "StationController.signInTemporaryStation",
          "StationController.signOutStation",
          "SystemInfoController.getSystemInfo");

  @ArchTest
  static final ArchRule AC7_everyEndpointIsProtectedOrOnThePublicList =
      methods()
          .that()
          .areMetaAnnotatedWith(RequestMapping.class)
          .should(callAProtectedServiceMethodOrBePublic())
          .because("a forgotten check would open an endpoint to everyone (spec A2.1 AC7)");

  private static ArchCondition<JavaMethod> callAProtectedServiceMethodOrBePublic() {
    return new ArchCondition<>("call a service method with @PreAuthorize, or be public") {
      @Override
      public void check(JavaMethod endpoint, ConditionEvents events) {
        String name = endpoint.getOwner().getSimpleName() + "." + endpoint.getName();
        boolean isPublic = PUBLIC_ENDPOINTS.contains(name);
        boolean isProtected = isProtected(endpoint);
        if (isPublic == isProtected) {
          String problem = isPublic ? " is protected, but also listed as public" : " is open";
          events.add(SimpleConditionEvent.violated(endpoint, name + problem));
        }
      }
    };
  }

  private static boolean isProtected(JavaMethod endpoint) {
    return endpoint.getMethodCallsFromSelf().stream()
        .filter(call -> call.getTargetOwner().getPackageName().startsWith("com.ncm.app.service"))
        .flatMap(call -> call.getTarget().resolveMember().stream())
        .anyMatch(method -> method.isMetaAnnotatedWith(PreAuthorize.class));
  }
}
