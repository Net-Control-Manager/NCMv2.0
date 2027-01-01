package com.ncm.app.dao.group;

import com.ncm.app.dao.DefaultOrCustomEntryRepository;
import com.ncm.app.model.group.GroupType;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupTypeRepository extends DefaultOrCustomEntryRepository<GroupType> {

  /**
   * Saves a custom Group Type, unless this User has one with the same name. Waits for a request
   * that saves the same one at the same time, so afterwards there is always exactly one.
   */
  @Modifying
  @Query(
      value =
          """
          INSERT INTO group_type (id, name, is_default, owner_id)
          VALUES (gen_random_uuid(), :name, false, :ownerId)
          ON CONFLICT (owner_id, lower(name)) WHERE NOT is_deleted DO NOTHING
          """,
      nativeQuery = true)
  void insertCustomIfNew(@Param("name") String name, @Param("ownerId") UUID ownerId);
}
