package com.ncm.app.service.group;

import com.ncm.app.dto.group.GroupFrequencyResponse;
import com.ncm.app.dto.group.GroupInvitationResponse;
import com.ncm.app.dto.group.GroupResponse;
import com.ncm.app.dto.group.GroupSummaryResponse;
import com.ncm.app.model.group.Group;
import com.ncm.app.model.group.GroupFrequency;
import com.ncm.app.model.group.ListedGroupInvitation;
import java.util.List;
import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface GroupMapper {

  GroupSummaryResponse toSummary(Group group, UUID logoVersion);

  GroupInvitationResponse toInvitation(ListedGroupInvitation invitation);

  GroupResponse toResponse(
      Group group, String groupType, List<GroupFrequencyResponse> frequencies, UUID logoVersion);

  @Mapping(target = "bandId", source = "saved.frequency.bandId")
  @Mapping(target = "frequency", source = "saved.frequency.frequency")
  @Mapping(target = "backupFrequency", source = "saved.frequency.backupFrequency")
  GroupFrequencyResponse toFrequency(GroupFrequency saved, String bandName);
}
