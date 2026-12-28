package com.ncm.app.model.email;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** An Admin-editable email template (spec A1.3 §3.3). Subject, HTML and text are Mustache. */
@Entity
@Table(name = "email_template")
@Getter
@Setter
public class EmailTemplate {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String templateKey;
  private String description;
  private String subjectTemplate;
  private String htmlTemplate;
  private String textTemplate;

  @Version private long version;

  private Instant updatedAt;

  protected EmailTemplate() {}
}
