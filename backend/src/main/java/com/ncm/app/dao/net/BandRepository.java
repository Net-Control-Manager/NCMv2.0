package com.ncm.app.dao.net;

import com.ncm.app.dao.DefaultOrCustomEntryRepository;
import com.ncm.app.model.net.Band;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BandRepository extends DefaultOrCustomEntryRepository<Band> {

  /**
   * What this User can choose for this Group, in no order. Also the custom Bands of others that the
   * Group already uses (spec A3.1 §5.5).
   */
  @Query(
      """
      SELECT band FROM Band band
      WHERE NOT band.isDeleted
        AND (band.isDefault OR band.ownerId = :userId
          OR band.id IN (
            SELECT saved.frequency.bandId FROM GroupFrequency saved
            WHERE saved.groupId = :groupId))
      """)
  List<Band> findActiveForGroup(@Param("groupId") UUID groupId, @Param("userId") UUID userId);
}
