package com.ncm.app.model.email;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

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

  /** Every value that NCM passes to the template, with a made-up example. */
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(updatable = false)
  private Map<String, Object> sampleValues;

  /** Without these, the email is useless. */
  @JdbcTypeCode(SqlTypes.ARRAY)
  @Column(updatable = false)
  private List<String> requiredValues;

  @Version private long version;

  private Instant updatedAt;

  protected EmailTemplate() {}
}
