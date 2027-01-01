package com.ncm.app.dao.net;

import com.ncm.app.dao.DefaultOrCustomEntryRepository;
import com.ncm.app.model.net.NetType;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NetTypeRepository extends DefaultOrCustomEntryRepository<NetType> {

  /**
   * What this User can choose for this Group, in no order. Also the custom Net Types of others that
   * a Net Template of the Group already uses (spec A3.1 §5.5).
   */
  @Query(
      """
      SELECT netType FROM NetType netType
      WHERE NOT netType.isDeleted
        AND (netType.isDefault OR netType.ownerId = :userId
          OR netType.id IN (
            SELECT template.netTypeId FROM NetTemplate template
            WHERE template.groupId = :groupId AND NOT template.isDeleted))
      """)
  List<NetType> findActiveForGroup(@Param("groupId") UUID groupId, @Param("userId") UUID userId);

  @Override
  @Modifying
  @Query(
      value =
          """
          INSERT INTO net_type (id, name, is_default, owner_id)
          VALUES (gen_random_uuid(), :name, false, :ownerId)
          ON CONFLICT (owner_id, lower(name)) WHERE NOT is_deleted DO NOTHING
          """,
      nativeQuery = true)
  void insertCustomIfNew(@Param("name") String name, @Param("ownerId") UUID ownerId);
}
