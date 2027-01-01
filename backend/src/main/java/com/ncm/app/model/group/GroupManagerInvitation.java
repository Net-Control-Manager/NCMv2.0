package com.ncm.app.model.group;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/** An email address that was invited to manage a Group (spec A3.2 AC10). */
@Entity
@Table(name = "group_manager_invitation")
@Getter
public class GroupManagerInvitation {

  @Id private UUID id;

  private UUID groupId;

  /** As {@code EmailAddresses.normalize} writes it, like the address of an account. */
  private String email;

  /** Null if an Admin invited them. */
  private UUID invitedByUserId;

  private Instant expiresAt;

  /**
   * Whether it stopped working before that, because its receiver stopped managing the Group. The
   * managers aren't told (spec A3.3 §6).
   */
  private boolean isEnded;

  protected GroupManagerInvitation() {}
}
