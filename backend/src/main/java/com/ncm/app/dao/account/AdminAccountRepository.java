package com.ncm.app.dao.account;

import com.ncm.app.model.account.AdminAccount;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Expects addresses as {@code EmailAddresses.normalize} writes them. Here, active means not
 * removed: the setup may still be open.
 */
public interface AdminAccountRepository extends JpaRepository<AdminAccount, UUID> {

  /** Completing the setup is what turns on TOTP. */
  String HAS_COMPLETED_SETUP =
      """
      EXISTS (
        SELECT 1 FROM totp_secret totp
        WHERE totp.account_name = 'admin:' || admin.id AND totp.is_active)
      """;

  String ACTIVE_WITH_COMPLETED_SETUP =
      "FROM admin_account admin WHERE NOT admin.is_deleted AND " + HAS_COMPLETED_SETUP;

  String ACTIVE_MATCHING_SEARCH =
      """
      FROM admin_account admin
      WHERE NOT admin.is_deleted
        AND position(lower(:text) IN lower(
          concat_ws(' ', admin.email, admin.first_name, admin.last_name))) > 0
        AND coalesce(CAST(:isSetupComplete AS boolean) =
      """
          + HAS_COMPLETED_SETUP
          + ", true)";

  @Query("SELECT admin FROM AdminAccount admin WHERE admin.email = :email AND NOT admin.isDeleted")
  Optional<AdminAccount> findActiveByEmail(@Param("email") String email);

  @Query("SELECT admin FROM AdminAccount admin WHERE admin.id = :id AND NOT admin.isDeleted")
  Optional<AdminAccount> findActiveById(@Param("id") UUID id);

  /**
   * Finds the text in the address or the name, ignoring case.
   *
   * @param isSetupComplete null for both kinds; the casts tell Postgres its type
   */
  @Query(
      value = "SELECT admin.* " + ACTIVE_MATCHING_SEARCH,
      countQuery = "SELECT count(*) " + ACTIVE_MATCHING_SEARCH,
      nativeQuery = true)
  Page<AdminAccount> searchActive(
      @Param("text") String text,
      @Param("isSetupComplete") Boolean isSetupComplete,
      Pageable pageable);

  @Query("SELECT count(admin) > 0 FROM AdminAccount admin WHERE admin.id = :id AND admin.isDeleted")
  boolean isDeleted(@Param("id") UUID id);

  /**
   * The Admins who can log in and manage others: not removed, and with a completed setup. Locks
   * them until the transaction ends. A second request waits here, and then no longer gets an Admin
   * whom the first one removed.
   */
  @Query(
      value =
          "SELECT admin.id "
              + ACTIVE_WITH_COMPLETED_SETUP
              + "ORDER BY admin.id FOR UPDATE OF admin",
      nativeQuery = true)
  List<UUID> lockActiveWithCompletedSetup();

  @Query(
      value = "SELECT admin.email " + ACTIVE_WITH_COMPLETED_SETUP + "ORDER BY admin.email",
      nativeQuery = true)
  List<String> findActiveEmailsWithCompletedSetup();

  /**
   * Saves a new account, or does nothing if an Admin has its address. One statement, so two
   * requests at the same time can't both succeed. A failed {@code save} would also write the
   * address to the log.
   */
  @Modifying
  @Query(
      value =
          """
          INSERT INTO admin_account (id, email) VALUES (:#{#admin.id}, :#{#admin.email})
          ON CONFLICT (email) WHERE NOT is_deleted DO NOTHING
          """,
      nativeQuery = true)
  void insertIfAddressIsFree(@Param("admin") AdminAccount admin);
}
