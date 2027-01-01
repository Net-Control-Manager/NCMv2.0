package com.ncm.app.dao.group;

import com.ncm.app.model.group.Group;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupRepository extends JpaRepository<Group, UUID> {

  @Query("SELECT grp FROM NcmGroup grp WHERE grp.id = :id AND NOT grp.isDeleted")
  Optional<Group> findActiveById(@Param("id") UUID id);
}
