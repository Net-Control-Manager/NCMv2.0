package com.ncm.app.service.group;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.IntegrationTest;
import com.ncm.TestAdmins;
import com.ncm.TestGroups;
import com.ncm.TestLogin;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.service.account.UserAccountService;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;

class GroupAccessServiceIntegrationTest extends IntegrationTest {

  private final GroupAccessService groupAccessService;
  private final UserAccountService userAccountService;
  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestLogin testLogin;
  private AccountName manager;
  private UUID groupId;

  @Autowired
  GroupAccessServiceIntegrationTest(
      GroupAccessService groupAccessService,
      UserAccountService userAccountService,
      TestGroups testGroups,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestLogin testLogin) {
    this.groupAccessService = groupAccessService;
    this.userAccountService = userAccountService;
    this.testGroups = testGroups;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testLogin = testLogin;
  }

  @BeforeEach
  void addGroupWithManager() {
    manager = addUser();
    groupId = testGroups.add("Test Club");
    testGroups.addManager(groupId, manager);
  }

  @AfterEach
  void deleteGroups() {
    testGroups.deleteAll();
  }

  @Test
  void AC5_everyManagerPasses() {
    AccountName other = addUser();
    testGroups.addManager(groupId, other);

    assertThatCode(requireManagerAs(manager, groupId)).doesNotThrowAnyException();
    assertThatCode(requireManagerAs(other, groupId)).doesNotThrowAnyException();
  }

  @Test
  void AC5_anyOtherUserGetsTheSameAnswerAsForAGroupThatDoesNotExist() {
    AccountName managerOfAnother = addUser();
    testGroups.addManager(testGroups.add("Other Club"), managerOfAnother);

    assertNotFound(addUser(), groupId);
    assertNotFound(managerOfAnother, groupId);
    assertNotFound(manager, UUID.randomUUID());
  }

  @Test
  void AC5_aDeletedGroupHasNoManagers() {
    testGroups.markDeleted(groupId);

    assertNotFound(manager, groupId);
  }

  /** The Group stays, and the account has its rights again if an Admin restores it (§5.4). */
  @Test
  void AC5_aDeletedAccountStaysInTheListOfManagersWithoutRights() {
    userAccountService.deleteUser(manager);
    assertRefused(manager, groupId);

    testUsers.restore(manager);
    assertThatCode(requireManagerAs(manager, groupId)).doesNotThrowAnyException();
  }

  @Test
  void AC5_aSuspendedManagerIsRefused() {
    testUsers.suspend(manager);

    assertRefused(manager, groupId);
  }

  /** So their answer says nothing about the Group either. */
  @Test
  void AC5_adminsAndGuestsAreRefusedWhetherOrNotTheGroupExists() {
    AccountName admin = testAdmins.add(UUID.randomUUID() + "@example.com", "password-for-tests");

    for (UUID id : new UUID[] {groupId, UUID.randomUUID()}) {
      assertRefused(admin, id);
      assertThatThrownBy(() -> groupAccessService.requireManager(id))
          .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }
  }

  private AccountName addUser() {
    return testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
  }

  private ThrowingCallable requireManagerAs(AccountName account, UUID id) {
    return () -> testLogin.runWithCode(account, () -> groupAccessService.requireManager(id));
  }

  private void assertNotFound(AccountName user, UUID id) {
    assertThatThrownBy(requireManagerAs(user, id))
        .isInstanceOf(NotFoundException.class)
        .hasMessage("This Group doesn't exist.");
  }

  private void assertRefused(AccountName account, UUID id) {
    assertThatThrownBy(requireManagerAs(account, id)).isInstanceOf(AccessDeniedException.class);
  }
}
