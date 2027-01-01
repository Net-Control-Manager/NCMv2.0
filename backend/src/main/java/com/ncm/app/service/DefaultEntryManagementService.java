package com.ncm.app.service;

import com.ncm.app.dao.DefaultOrCustomEntryRepository;
import com.ncm.app.dao.group.GroupTypeRepository;
import com.ncm.app.dao.net.BandRepository;
import com.ncm.app.dao.net.NetTypeRepository;
import com.ncm.app.dto.DefaultEntryKind;
import com.ncm.app.dto.DefaultEntryRequest;
import com.ncm.app.dto.DefaultEntryResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.AdminActionKind;
import com.ncm.app.model.DefaultOrCustomEntry;
import com.ncm.app.model.group.GroupType;
import com.ncm.app.model.net.Band;
import com.ncm.app.model.net.NetType;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.service.group.GroupVersions;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * How Admins manage the default Group Types, Net Types and Bands (spec A3.7 AC5). Nothing here
 * touches a custom entry, which belongs to the User who typed it.
 */
@Service
@RequiredArgsConstructor
public class DefaultEntryManagementService {

  private final GroupTypeRepository groupTypeRepository;
  private final NetTypeRepository netTypeRepository;
  private final BandRepository bandRepository;
  private final DefaultOrCustomEntryMapper defaultOrCustomEntryMapper;
  private final AdminActionService adminActionService;

  /** In the order in which Users see them. */
  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public List<DefaultEntryResponse> findEntries(DefaultEntryKind kind) {
    return repositoryOf(kind).findActiveDefaults().stream()
        .map(defaultOrCustomEntryMapper::toDefaultEntry)
        .toList();
  }

  /** Puts it at the end. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public DefaultEntryResponse addEntry(DefaultEntryKind kind, DefaultEntryRequest request) {
    String name = request.name().strip();
    requireNewName(kind, name, lockEntries(kind));
    int position = repositoryOf(kind).findLastPosition() + 1;
    DefaultOrCustomEntry added =
        switch (kind) {
          case GROUP_TYPE -> groupTypeRepository.save(new GroupType(name, position));
          case NET_TYPE -> netTypeRepository.save(new NetType(name, position));
          case BAND -> bandRepository.save(new Band(name, position));
        };
    recordAction(AdminActionKind.DEFAULT_ENTRY_ADDED, kind, added.getId());
    return defaultOrCustomEntryMapper.toDefaultEntry(added);
  }

  /** Everything that uses it then shows the new name. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public DefaultEntryResponse renameEntry(
      DefaultEntryKind kind, UUID id, long seenVersion, DefaultEntryRequest request) {
    List<? extends DefaultOrCustomEntry> entries = lockEntries(kind);
    DefaultOrCustomEntry entry = findEntry(kind, id, seenVersion, entries);
    String name = request.name().strip();
    requireNewName(kind, name, entries.stream().filter(other -> other != entry).toList());
    entry.rename(name);
    repositoryOf(kind).flush();
    recordAction(AdminActionKind.DEFAULT_ENTRY_RENAMED, kind, id);
    return defaultOrCustomEntryMapper.toDefaultEntry(entry);
  }

  /** Only marked, so it stays where it is used. Nobody can choose it any more. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public void removeEntry(DefaultEntryKind kind, UUID id, long seenVersion) {
    findEntry(kind, id, seenVersion, lockEntries(kind)).markDeleted();
    recordAction(AdminActionKind.DEFAULT_ENTRY_REMOVED, kind, id);
  }

  /** Two Admins at once take turns, so they can't add the same name or the same position. */
  private List<? extends DefaultOrCustomEntry> lockEntries(DefaultEntryKind kind) {
    repositoryOf(kind).lockDefaults(kind.name());
    return repositoryOf(kind).findActiveDefaults();
  }

  private static DefaultOrCustomEntry findEntry(
      DefaultEntryKind kind,
      UUID id,
      long seenVersion,
      List<? extends DefaultOrCustomEntry> entries) {
    DefaultOrCustomEntry entry =
        entries.stream()
            .filter(saved -> saved.getId().equals(id))
            .findFirst()
            .orElseThrow(() ->
                new NotFoundException(
                    "This default %s doesn't exist any more.".formatted(kind.getLabel())));
    GroupVersions.requireUnchanged(entry.getVersion(), seenVersion);
    return entry;
  }

  private static void requireNewName(
      DefaultEntryKind kind, String name, List<? extends DefaultOrCustomEntry> others) {
    if (others.stream().anyMatch(other -> other.getName().equalsIgnoreCase(name))) {
      throw new BusinessRuleException(
          "DEFAULT_ENTRY_EXISTS",
          "There is already a default %s with this name.".formatted(kind.getLabel()));
    }
  }

  private void recordAction(AdminActionKind action, DefaultEntryKind kind, UUID id) {
    adminActionService.recordAction(action, id.toString(), kind.getLabel());
  }

  private DefaultOrCustomEntryRepository<? extends DefaultOrCustomEntry> repositoryOf(
      DefaultEntryKind kind) {
    return switch (kind) {
      case GROUP_TYPE -> groupTypeRepository;
      case NET_TYPE -> netTypeRepository;
      case BAND -> bandRepository;
    };
  }
}
