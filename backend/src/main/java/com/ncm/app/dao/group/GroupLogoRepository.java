package com.ncm.app.dao.group;

import com.ncm.app.model.group.GroupLogo;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupLogoRepository extends JpaRepository<GroupLogo, UUID> {

  /** Which of these Groups have a logo. */
  @Query("SELECT logo.groupId FROM GroupLogo logo WHERE logo.groupId IN :groupIds")
  Set<UUID> findGroupsWithLogo(@Param("groupIds") Collection<UUID> groupIds);

  /** Adds or replaces the logo. */
  @Modifying
  @Query(
      value =
          """
          INSERT INTO group_logo (group_id, image) VALUES (:groupId, :image)
          ON CONFLICT (group_id) DO UPDATE SET image = EXCLUDED.image
          """,
      nativeQuery = true)
  void saveLogo(@Param("groupId") UUID groupId, @Param("image") byte[] image);
}
