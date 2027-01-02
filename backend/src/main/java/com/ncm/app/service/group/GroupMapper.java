package com.ncm.app.service.group;

import com.ncm.app.dto.group.GroupFrequencyResponse;
import com.ncm.app.dto.group.GroupInvitationResponse;
import com.ncm.app.dto.group.GroupManagerResponse;
import com.ncm.app.dto.group.GroupResponse;
import com.ncm.app.dto.group.GroupSearchRequest;
import com.ncm.app.dto.group.GroupSummaryResponse;
import com.ncm.app.dto.group.ListedGroupResponse;
import com.ncm.app.dto.group.ListedManagerResponse;
import com.ncm.app.dto.group.ManagerInvitationResponse;
import com.ncm.app.model.account.UserAccount;
import com.ncm.app.model.group.Group;
import com.ncm.app.model.group.GroupFrequency;
import com.ncm.app.model.group.GroupListFilter;
import com.ncm.app.model.group.GroupManager;
import com.ncm.app.model.group.GroupManagerInvitation;
import com.ncm.app.model.group.ListedGroup;
import com.ncm.app.model.group.ListedGroupInvitation;
import com.ncm.app.model.net.Band;
import com.ncm.app.model.station.Station;
import com.ncm.app.util.Callsigns;
import com.ncm.app.util.EmailAddresses;
import java.util.List;
import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.Named;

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

  /**
   * @param station null if they have none
   */
  @Mapping(target = "id", source = "manager.id")
  @Mapping(target = "callsign", source = "station.callsign")
  @Mapping(target = "firstName", source = "station.shownFirstName")
  @Mapping(target = "lastName", source = "station.shownLastName")
  @Mapping(target = "email", source = "user.email")
  @Mapping(target = "isSuspended", source = "user.suspended")
  ListedManagerResponse toListedManager(GroupManager manager, UserAccount user, Station station);

  ListedGroupResponse toListedGroup(ListedGroup group);

  @Mapping(target = "partOfCallsign", source = "text", qualifiedByName = "callsign")
  @Mapping(target = "partOfEmail", source = "text", qualifiedByName = "email")
  GroupListFilter toFilter(GroupSearchRequest request);

  @Named("callsign")
  default String toCallsign(String text) {
    return Callsigns.normalize(text);
  }

  @Named("email")
  default String toEmail(String text) {
    return EmailAddresses.normalize(text);
  }

  @Mapping(target = "isDeleted", source = "group.deleted")
  GroupResponse toResponse(
      Group group, String groupType, List<GroupFrequencyResponse> frequencies, UUID logoVersion);

  @Mapping(target = "id", source = "saved.id")
  @Mapping(target = "version", source = "saved.version")
  @Mapping(target = "bandId", source = "band.id")
  @Mapping(target = "bandName", source = "band.name")
  @Mapping(target = "isBandRemoved", source = "band.deleted")
  @Mapping(target = "frequency", source = "saved.frequency.frequency")
  @Mapping(target = "backupFrequency", source = "saved.frequency.backupFrequency")
  GroupFrequencyResponse toFrequency(GroupFrequency saved, Band band);
}
