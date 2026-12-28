package com.ncm.app.dao.email;

import com.ncm.app.model.email.EmailTemplate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailTemplateRepository extends JpaRepository<EmailTemplate, Long> {

  Optional<EmailTemplate> findByTemplateKey(String templateKey);

  List<EmailTemplate> findAllByOrderByTemplateKey();
}
