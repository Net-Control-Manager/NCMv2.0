package com.ncm.app.dao.group;

import com.ncm.app.model.group.GroupLogo;
import com.ncm.app.model.group.ListedGroupLogo;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupLogoRepository extends JpaRepository<GroupLogo, UUID> {

  /** For those of these Groups that have a logo. */
  @Query(
      """
      SELECT new com.ncm.app.model.group.ListedGroupLogo(logo.groupId, logo.version)
      FROM GroupLogo logo WHERE logo.groupId IN :groupIds
      """)
  List<ListedGroupLogo> findLogosOf(@Param("groupIds") Collection<UUID> groupIds);

  @Query("SELECT logo.version FROM GroupLogo logo WHERE logo.groupId = :groupId")
  Optional<UUID> findVersion(@Param("groupId") UUID groupId);

  /** Adds or replaces the logo. */
  @Modifying
  @Query(
      value =
          """
          INSERT INTO group_logo (group_id, image) VALUES (:groupId, :image)
          ON CONFLICT (group_id) DO UPDATE
            SET image = EXCLUDED.image, version = EXCLUDED.version
          """,
      nativeQuery = true)
  void saveLogo(@Param("groupId") UUID groupId, @Param("image") byte[] image);
}
