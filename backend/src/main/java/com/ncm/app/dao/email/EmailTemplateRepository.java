package com.ncm.app.dao.email;

import com.ncm.app.model.email.EmailTemplate;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmailTemplateRepository extends JpaRepository<EmailTemplate, Long> {

  Optional<EmailTemplate> findByTemplateKey(String templateKey);

  /** Finds the text in the key, the description or the subject, ignoring case. */
  @Query(
      """
      SELECT template FROM EmailTemplate template
      WHERE locate(lower(:text), lower(template.templateKey)) > 0
        OR locate(lower(:text), lower(template.description)) > 0
        OR locate(lower(:text), lower(template.subjectTemplate)) > 0
      """)
  Page<EmailTemplate> search(@Param("text") String text, Pageable pageable);
}
