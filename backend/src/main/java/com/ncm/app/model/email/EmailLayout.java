package com.ncm.app.model.email;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** The one layout every email is wrapped in (spec A1.3 §7.2). {@code {{{body}}}} marks the spot. */
@Entity
@Table(name = "email_layout")
@Getter
@Setter
public class EmailLayout {

  /** There is only one layout; the table allows no other id. */
  public static final short ONLY_ID = 1;

  @Id private Short id;

  private String htmlLayout;
  private String textLayout;

  @Version private long version;

  private Instant updatedAt;

  protected EmailLayout() {}
}
