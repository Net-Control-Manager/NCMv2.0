package com.ncm.app.model.group;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;

/** The picture of a Group. Stands alone, so that lists of Groups don't load it. */
@Entity
@Table(name = "group_logo")
@Getter
public class GroupLogo {

  @Id private UUID groupId;

  /** PNG, at most 100 pixels wide and high. */
  private byte[] image;

  /** Another one with every new picture, also after the logo was removed. */
  private UUID version;

  protected GroupLogo() {}
}
