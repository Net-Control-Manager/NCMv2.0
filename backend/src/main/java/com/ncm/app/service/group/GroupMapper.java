package com.ncm.app.service.group;

import com.ncm.app.dto.group.GroupFrequencyResponse;
import com.ncm.app.dto.group.GroupInvitationResponse;
import com.ncm.app.dto.group.GroupManagerResponse;
import com.ncm.app.dto.group.GroupResponse;
import com.ncm.app.dto.group.GroupSummaryResponse;
import com.ncm.app.dto.group.ManagerInvitationResponse;
import com.ncm.app.model.group.Group;
import com.ncm.app.model.group.GroupFrequency;
import com.ncm.app.model.group.GroupManager;
import com.ncm.app.model.group.GroupManagerInvitation;
import com.ncm.app.model.group.ListedGroupInvitation;
import com.ncm.app.model.station.Station;
import java.util.List;
import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface GroupMapper {

  GroupSummaryResponse toSummary(Group group, UUID logoVersion);

  GroupInvitationResponse toInvitation(ListedGroupInvitation invitation);

  ManagerInvitationResponse toManagerInvitation(GroupManagerInvitation invitation);

  /**
   * @param station null if they have none. Only then expects the email address
   */
  @Mapping(target = "id", source = "manager.id")
  @Mapping(target = "callsign", source = "station.callsign")
  @Mapping(target = "firstName", source = "station.shownFirstName")
  @Mapping(target = "lastName", source = "station.shownLastName")
  @Mapping(target = "email", source = "email")
  GroupManagerResponse toManager(
      GroupManager manager, Station station, String email, boolean isYou);

  GroupResponse toResponse(
      Group group, String groupType, List<GroupFrequencyResponse> frequencies, UUID logoVersion);

  @Mapping(target = "bandId", source = "saved.frequency.bandId")
  @Mapping(target = "frequency", source = "saved.frequency.frequency")
  @Mapping(target = "backupFrequency", source = "saved.frequency.backupFrequency")
  GroupFrequencyResponse toFrequency(GroupFrequency saved, String bandName);
}
