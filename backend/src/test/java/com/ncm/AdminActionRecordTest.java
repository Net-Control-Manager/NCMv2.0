package com.ncm;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

import com.ncm.app.dao.ExternalServiceKeyRepository;
import com.ncm.app.service.adminaction.AdminActionService;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption.DoNotIncludeTests;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Specs A2.2 AC26 and A2.7 AC3: a new endpoint that can change something as an Admin fails the
 * build until its service records the action and asks for a recent code, or until it is added here
 * on purpose. That the record is in the same transaction is up to {@link AdminActionService}.
 * Endpoints that only a User may call are left out. Admin actions that don't come from an endpoint
 * have their own tests.
 */
@AnalyzeClasses(packagesOf = NcmApplication.class, importOptions = DoNotIncludeTests.class)
class AdminActionRecordTest {

  /** Endpoints that no User login is needed for, and that change nothing as an Admin. */
  private static final Set<String> NOT_RECORDED =
      Set.of(
          // Prepares an authenticator app that does nothing until the setup is completed.
          "AdminSetupController.startTotp",
          // Anyone can ask for a link for any address, so there is no Admin to name.
          "PasswordResetController.requestAdminResetLink",
          "PasswordResetController.requestUserResetLink",
          // Visitors without an Admin account.
          "SignUpController.completeSignUp",
          "SignUpController.requestSignUpLink",
          "StationController.signInStation",
          "StationController.signInTemporaryStation",
          "StationController.signOutStation",
          // Previews: they save nothing.
          "EmailLayoutController.previewEmailLayout",
          "EmailTemplateController.previewEmailTemplate",
          // Searches: they are POST only to keep the search text out of nginx's log.
          "AdminActionController.searchAdminActions",
          "AdminController.searchAdmins",
          "AdminGroupController.searchGroups",
          "AdminStationController.searchStations",
          "EmailLogController.searchEmailLog",
          "EmailTemplateController.searchEmailTemplates",
          "SystemErrorController.searchSystemErrors",
          "SystemLogController.searchSystemLog",
          "StationTokenController.searchStationTokens",
          "UserController.searchUsers");

  /**
   * The rules that ask for a recent code, or that no Admin passes. Endpoints without any rule are
   * on the list of {@link EndpointProtectionTest}.
   */
  private static final Pattern STRICT_RULE =
      Pattern.compile("@accessRules\\.(adminWithRecentCode|user\\w*)\\(\\)");

  /** Changes that a spec allows without a code from the last 10 minutes. */
  private static final Set<String> WITHOUT_RECENT_CODE =
      Set.of(
          // This Admin has no authenticator app yet, so there is no code to ask for.
          "AdminSetupController.startTotp",
          "AdminSetupController.completeSetup",
          // Only gives up rights, also after the time is over (spec A2.7 AC10).
          "ImpersonationController.stopImpersonation",
          // Needs the link from the email (spec A2.2 AC6).
          "AdminController.confirmAdminEmailChange",
          // Nothing is lost by it (spec A2.3 AC12).
          "FccLicenseImportController.startLicenseImport",
          // Previews: they save nothing.
          "EmailLayoutController.previewEmailLayout",
          "EmailTemplateController.previewEmailTemplate",
          // Searches.
          "AdminActionController.searchAdminActions",
          "AdminController.searchAdmins",
          "AdminGroupController.searchGroups",
          "AdminStationController.searchStations",
          "EmailLogController.searchEmailLog",
          "EmailTemplateController.searchEmailTemplates",
          "SystemErrorController.searchSystemErrors",
          "SystemLogController.searchSystemLog",
          "StationTokenController.searchStationTokens",
          "UserController.searchUsers");

  @ArchTest
  static final ArchRule A27_AC3_everyChangeByAnAdminNeedsARecentCodeOrIsOnTheList =
      methods()
          .that()
          .areMetaAnnotatedWith(RequestMapping.class)
          .and()
          .areNotAnnotatedWith(GetMapping.class)
          .should(needARecentCodeOrBeOnTheList())
          .because("a stolen session must not be enough for a change (spec A2.7 AC3)");

  @ArchTest
  static final ArchRule AC26_everyAdminActionIsRecordedOrOnTheList =
      methods()
          .that()
          .areMetaAnnotatedWith(RequestMapping.class)
          .and()
          .areNotAnnotatedWith(GetMapping.class)
          .should(recordTheAdminActionOrBeOnTheList())
          .because("every Admin action is recorded with the Admin who did it (spec A2.2 AC26)");

  private static ArchCondition<JavaMethod> recordTheAdminActionOrBeOnTheList() {
    return new ArchCondition<>("record the Admin action, or be on the list") {
      @Override
      public void check(JavaMethod endpoint, ConditionEvents events) {
        if (isOnlyForUsers(endpoint)) {
          return;
        }
        String name = EndpointCalls.nameOf(endpoint);
        boolean isListed = NOT_RECORDED.contains(name);
        if (isListed == isRecorded(endpoint)) {
          String problem = isListed ? " is recorded, but also on the list" : " isn't recorded";
          events.add(SimpleConditionEvent.violated(endpoint, name + problem));
        }
      }
    };
  }

  private static ArchCondition<JavaMethod> needARecentCodeOrBeOnTheList() {
    return new ArchCondition<>("need a recent code, or be on the list") {
      @Override
      public void check(JavaMethod endpoint, ConditionEvents events) {
        String name = EndpointCalls.nameOf(endpoint);
        if (WITHOUT_RECENT_CODE.contains(name) == hasOnlyStrictRules(endpoint)) {
          events.add(
              SimpleConditionEvent.violated(
                  endpoint, name + " needs no recent code, or is on the list without a reason"));
        }
      }
    };
  }

  private static boolean isOnlyForUsers(JavaMethod endpoint) {
    return hasRule(endpoint, "@accessRules.user");
  }

  private static boolean hasRule(JavaMethod endpoint, String startOfRule) {
    return EndpointCalls.accessRulesOf(endpoint).stream()
        .anyMatch(rule -> rule.startsWith(startOfRule));
  }

  private static boolean hasOnlyStrictRules(JavaMethod endpoint) {
    return EndpointCalls.accessRulesOf(endpoint).stream()
        .allMatch(rule -> STRICT_RULE.matcher(rule).matches());
  }

  private static boolean isRecorded(JavaMethod endpoint) {
    return EndpointCalls.reaches(endpoint, AdminActionRecordTest::writesARecord);
  }

  private static boolean writesARecord(JavaMethod method) {
    return method.getOwner().isEquivalentTo(AdminActionService.class)
        || (method.getOwner().isEquivalentTo(ExternalServiceKeyRepository.class)
            && method.getName().equals("saveKeyAndAuditRow"));
  }
}
