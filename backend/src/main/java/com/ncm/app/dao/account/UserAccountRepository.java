package com.ncm.app.dao.account;

import com.ncm.app.model.account.UserAccount;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Expects addresses as {@code EmailAddresses.normalize} writes them. */
public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {

  /** Also finds suspended and deleted accounts. */
  Optional<UserAccount> findByEmail(String email);

  /** Only finds an account that may log in: not suspended and not deleted. */
  @Query(
      """
      SELECT user FROM UserAccount user
      WHERE user.email = :email AND NOT user.isSuspended AND NOT user.isDeleted
      """)
  Optional<UserAccount> findActiveByEmail(@Param("email") String email);

  /** Like {@link #findActiveByEmail}, by the callsign of the User's ham or GMRS Station. */
  @Query(
      """
      SELECT user FROM UserAccount user
      JOIN Station station ON station.id = user.hamStationId OR station.id = user.gmrsStationId
      WHERE station.callsign = :callsign AND NOT station.isDeactivated
        AND NOT user.isSuspended AND NOT user.isDeleted
      """)
  Optional<UserAccount> findActiveByCallsign(@Param("callsign") String callsign);

  boolean existsByIdAndUsesEmailCodesTrue(UUID id);

  boolean existsByIdAndMustUseAppTrue(UUID id);

  @Query(
      """
      SELECT count(user) > 0 FROM UserAccount user
      WHERE user.id = :id AND (user.isSuspended OR user.isDeleted)
      """)
  boolean isSuspendedOrDeleted(@Param("id") UUID id);

  /** Whether any User has this Station as their ham or GMRS Station. */
  @Query(
      """
      SELECT count(user) > 0 FROM UserAccount user
      WHERE user.hamStationId = :stationId OR user.gmrsStationId = :stationId
      """)
  boolean isClaimed(@Param("stationId") long stationId);

  /**
   * Finds accounts by part of their address or of the callsign of a Station.
   *
   * @param status the name of a {@code UserStatus}, or null for all
   */
  @Query(
      """
      SELECT user FROM UserAccount user
      WHERE (locate(:partOfEmail, user.email) > 0
          OR EXISTS (
            SELECT station.id FROM Station station
            WHERE station.id IN (user.hamStationId, user.gmrsStationId)
              AND locate(:partOfCallsign, station.callsign) > 0))
        AND (:status IS NULL
          OR :status = 'ACTIVE' AND NOT user.isSuspended AND NOT user.isDeleted
          OR :status = 'SUSPENDED' AND user.isSuspended
          OR :status = 'DELETED' AND user.isDeleted)
      """)
  Page<UserAccount> search(
      @Param("partOfEmail") String partOfEmail,
      @Param("partOfCallsign") String partOfCallsign,
      @Param("status") String status,
      Pageable pageable);

  /**
   * Saves a new account and returns 1, or returns 0 if any account has its address. One statement,
   * so two requests at the same time can't both succeed. A failed {@code save} would also write the
   * address to the log.
   */
  @Modifying
  @Query(
      value =
          """
          INSERT INTO user_account (id, email, password_hash, phone_number)
          VALUES (
            :#{#user.id}, :#{#user.email}, :#{#user.passwordHash},
            CAST(:#{#user.phoneNumber} AS text))
          ON CONFLICT (email) DO NOTHING
          """,
      nativeQuery = true)
  int insertIfAddressIsFree(@Param("user") UserAccount user);
}
