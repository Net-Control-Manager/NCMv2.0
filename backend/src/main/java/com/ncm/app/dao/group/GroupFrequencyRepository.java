package com.ncm.app.dao.group;

import com.ncm.app.model.group.GroupFrequency;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupFrequencyRepository extends JpaRepository<GroupFrequency, UUID> {

  List<GroupFrequency> findByGroupIdOrderByPosition(UUID groupId);
}
