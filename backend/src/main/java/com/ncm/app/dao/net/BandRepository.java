package com.ncm.app.dao.net;

import com.ncm.app.dao.DefaultOrCustomEntryRepository;
import com.ncm.app.model.net.Band;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BandRepository extends DefaultOrCustomEntryRepository<Band> {

  /**
   * What this User can choose for this Group, in no order. Also the custom Bands of others that the
   * Group already uses (spec A3.1 §5.5), for its own frequencies or in a Net Template.
   */
  @Query(
      """
      SELECT band FROM Band band
      WHERE NOT band.isDeleted
        AND (band.isDefault OR band.ownerId = :userId
          OR band.id IN (
            SELECT saved.frequency.bandId FROM GroupFrequency saved
            WHERE saved.groupId = :groupId)
          OR band.id IN (
            SELECT bandId FROM NetTemplate template JOIN template.bandIds bandId
            WHERE template.groupId = :groupId AND NOT template.isDeleted)
          OR band.id IN (
            SELECT used.bandId FROM NetTemplate template JOIN template.frequencies used
            WHERE template.groupId = :groupId AND NOT template.isDeleted))
      """)
  List<Band> findActiveForGroup(@Param("groupId") UUID groupId, @Param("userId") UUID userId);

  @Override
  @Modifying
  @Query(
      value =
          """
          INSERT INTO band (id, name, is_default, owner_id)
          VALUES (gen_random_uuid(), :name, false, :ownerId)
          ON CONFLICT (owner_id, lower(name)) WHERE NOT is_deleted DO NOTHING
          """,
      nativeQuery = true)
  void insertCustomIfNew(@Param("name") String name, @Param("ownerId") UUID ownerId);
}
