package com.ncm.app.model.email;

import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.Setter;

/** What was attached to a logged email. The bytes themselves are never stored. */
@Embeddable
@Getter
@Setter
public class EmailLogAttachment {

  private String fileName;
  private String contentType;
  private long sizeBytes;
}
