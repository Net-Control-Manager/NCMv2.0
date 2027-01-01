package com.ncm.app.dao.net;

import com.ncm.app.dao.group.GroupEntryRepository;
import com.ncm.app.model.net.NetTemplate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NetTemplateRepository extends GroupEntryRepository<NetTemplate> {

  @Query(
      """
      SELECT template FROM NetTemplate template
      WHERE template.rollCallId = :rollCallId AND NOT template.isDeleted
      """)
  List<NetTemplate> findActiveWithRollCall(@Param("rollCallId") UUID rollCallId);
}
