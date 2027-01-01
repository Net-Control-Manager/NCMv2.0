package com.ncm.app.dao.group;

import com.ncm.app.model.group.GroupManagerInvitation;
import com.ncm.app.model.group.ListedGroupInvitation;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Expects addresses as {@code EmailAddresses.normalize} writes them. */
public interface GroupManagerInvitationRepository
    extends JpaRepository<GroupManagerInvitation, UUID> {

  /** Inviting the same address to the same Group again only makes the invitation last longer. */
  @Modifying
  @Query(
      value =
          """
          INSERT INTO group_manager_invitation (id, group_id, email, invited_by_user_id, expires_at)
          VALUES (gen_random_uuid(), :groupId, :email, :invitedBy, :expiresAt)
          ON CONFLICT (group_id, email) DO UPDATE
            SET invited_by_user_id = EXCLUDED.invited_by_user_id, expires_at = EXCLUDED.expires_at
          """,
      nativeQuery = true)
  void saveInvitation(
      @Param("groupId") UUID groupId,
      @Param("email") String email,
      @Param("invitedBy") UUID invitedBy,
      @Param("expiresAt") Instant expiresAt);

  /** What this address was invited to and can still accept. */
  @Query(
      """
      SELECT new com.ncm.app.model.group.ListedGroupInvitation(
        invitation.id, grp.name, grp.callsign, invitation.expiresAt)
      FROM GroupManagerInvitation invitation JOIN NcmGroup grp ON grp.id = invitation.groupId
      WHERE invitation.email = :email AND invitation.expiresAt > :now AND NOT grp.isDeleted
      ORDER BY lower(grp.name), invitation.id
      """)
  List<ListedGroupInvitation> findOpenOf(@Param("email") String email, @Param("now") Instant now);

  /** Only if it was sent to this address and can still be accepted. */
  @Query(
      """
      SELECT invitation FROM GroupManagerInvitation invitation
      JOIN NcmGroup grp ON grp.id = invitation.groupId
      WHERE invitation.id = :id AND invitation.email = :email AND invitation.expiresAt > :now
        AND NOT grp.isDeleted
      """)
  Optional<GroupManagerInvitation> findOpen(
      @Param("id") UUID id, @Param("email") String email, @Param("now") Instant now);

  @Modifying
  @Query("DELETE FROM GroupManagerInvitation invitation WHERE invitation.id = :id")
  int deleteInvitation(@Param("id") UUID id);

  @Modifying
  @Query("DELETE FROM GroupManagerInvitation invitation WHERE invitation.expiresAt <= :now")
  void deleteExpired(@Param("now") Instant now);
}
