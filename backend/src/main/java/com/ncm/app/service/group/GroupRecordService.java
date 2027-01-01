package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.group.GroupManagerRepository;
import com.ncm.app.dao.group.GroupRepository;
import com.ncm.app.dto.group.CreateGroupRequest;
import com.ncm.app.dto.group.GroupFrequencyResponse;
import com.ncm.app.dto.group.GroupResponse;
import com.ncm.app.dto.group.GroupSummaryResponse;
import com.ncm.app.model.ImpersonatedChange;
import com.ncm.app.model.group.Group;
import com.ncm.app.model.group.GroupManager;
import com.ncm.app.model.group.GroupType;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.util.Texts;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The stored Groups. Doesn't check who is calling: the services that use it do. */
@Service
@RequiredArgsConstructor
public class GroupRecordService {

  private final GroupRepository groupRepository;
  private final GroupManagerRepository groupManagerRepository;
  private final GroupTypeService groupTypeService;
  private final GroupFrequencyService groupFrequencyService;
  private final GroupMapper groupMapper;
  private final AdminActionService adminActionService;

  @Transactional(readOnly = true)
  List<GroupSummaryResponse> findGroupsOf(AccountName manager) {
    return groupRepository.findActiveOfManager(manager.id()).stream()
        .map(groupMapper::toSummary)
        .toList();
  }

  /** AC3: with all its information, and with this User as its first manager. */
  @Transactional
  GroupResponse createGroup(AccountName user, CreateGroupRequest request) {
    GroupType type = groupTypeService.findOrAddGroupType(user, request.groupType().strip());
    Group group = new Group(request.name().strip(), type.getId(), request.callsign().strip());
    group.describe(Texts.stripToNull(request.website()), Texts.stripToNull(request.description()));
    groupRepository.save(group);
    groupManagerRepository.save(new GroupManager(group.getId(), user.id(), user.id()));
    List<GroupFrequencyResponse> frequencies =
        groupFrequencyService.addFrequencies(group.getId(), user, request.frequencies());
    adminActionService.recordIfImpersonated(ImpersonatedChange.GROUP_CREATED, group.getId());
    return groupMapper.toResponse(group, type.getName(), frequencies);
  }
}
