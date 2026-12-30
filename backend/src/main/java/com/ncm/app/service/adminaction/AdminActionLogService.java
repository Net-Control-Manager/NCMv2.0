package com.ncm.app.service.adminaction;

import com.ncm.app.dao.AdminActionRepository;
import com.ncm.app.dao.ExternalServiceKeyRepository;
import com.ncm.app.dao.account.AdminAccountRepository;
import com.ncm.app.dto.AdminActionResponse;
import com.ncm.app.dto.AdminActionSearchRequest;
import com.ncm.app.model.AdminActionFilter;
import com.ncm.app.model.AdminActionKind;
import com.ncm.app.model.RecordedAdminAction;
import com.ncm.app.model.account.AdminAccount;
import com.ncm.app.service.SortRules;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/**
 * Shows the record of Admin actions (spec A2.7 AC24). It is in two databases, because the changes
 * to service keys are recorded beside the keys. No query can read both, so they are put together
 * here.
 */
@Service
@RequiredArgsConstructor
public class AdminActionLogService {

  private static final String HAPPENED_AT = "happenedAt";

  private final AdminActionRepository adminActionRepository;
  private final ExternalServiceKeyRepository externalServiceKeyRepository;
  private final AdminAccountRepository adminAccountRepository;

  @PreAuthorize("@accessRules.admin()")
  public Page<AdminActionResponse> searchActions(
      AdminActionSearchRequest request, Pageable pageable) {
    Pageable page = SortRules.sortedPage(pageable, Set.of(HAPPENED_AT), "id");
    Map<UUID, String> admins = nameAllAdmins();
    AdminActionFilter filter = filterFor(request.text(), admins);
    List<AdminActionResponse> actions =
        findActions(filter, page).stream().map(action -> toResponse(action, admins)).toList();
    long total =
        adminActionRepository.count(filter) + externalServiceKeyRepository.countChanges(filter);
    return new PageImpl<>(actions, page, total);
  }

  /** There are only a few. Removed ones too: what they did stays. */
  private Map<UUID, String> nameAllAdmins() {
    return adminAccountRepository.findAll().stream()
        .collect(Collectors.toMap(AdminAccount::getId, AdminActionLogService::nameOf));
  }

  /** An invited Admin has no name yet. */
  private static String nameOf(AdminAccount admin) {
    return admin.getFirstName() == null
        ? admin.getEmail()
        : "%s %s, %s".formatted(admin.getFirstName(), admin.getLastName(), admin.getEmail());
  }

  private static AdminActionFilter filterFor(String text, Map<UUID, String> admins) {
    Set<UUID> adminIds =
        admins.entrySet().stream()
            .filter(admin -> contains(admin.getValue(), text))
            .map(Map.Entry::getKey)
            .collect(Collectors.toSet());
    Set<String> kinds =
        Arrays.stream(AdminActionKind.values())
            .filter(kind -> contains(kind.getLabel(), text))
            .map(AdminActionKind::name)
            .collect(Collectors.toSet());
    return new AdminActionFilter(adminIds, kinds);
  }

  private static boolean contains(String value, String text) {
    return value.toLowerCase(Locale.ROOT).contains(text.toLowerCase(Locale.ROOT));
  }

  /** Whatever is on this page is among the first ones of its own database, up to the page's end. */
  private List<RecordedAdminAction> findActions(AdminActionFilter filter, Pageable page) {
    Sort.Direction direction = page.getSort().stream().findFirst().orElseThrow().getDirection();
    long end = page.getOffset() + page.getPageSize();
    Comparator<RecordedAdminAction> oldestFirst =
        Comparator.comparing(RecordedAdminAction::happenedAt);
    return Stream.concat(
            adminActionRepository.find(filter, direction, end).stream(),
            externalServiceKeyRepository.findChanges(filter, direction, end).stream())
        .sorted(direction.isAscending() ? oldestFirst : oldestFirst.reversed())
        .skip(page.getOffset())
        .limit(page.getPageSize())
        .toList();
  }

  private static AdminActionResponse toResponse(
      RecordedAdminAction action, Map<UUID, String> admins) {
    return new AdminActionResponse(
        action.id(),
        action.happenedAt(),
        action.kind().getLabel(),
        adminOf(action, admins),
        subjectOf(action, admins),
        action.detail());
  }

  private static String adminOf(RecordedAdminAction action, Map<UUID, String> admins) {
    if (action.kind() == AdminActionKind.FIRST_ADMIN_CREATED) {
      return "NCM itself";
    }
    return action.adminId() == null
        ? "Unknown"
        : admins.getOrDefault(action.adminId(), action.adminId().toString());
  }

  private static String subjectOf(RecordedAdminAction action, Map<UUID, String> admins) {
    return admins.entrySet().stream()
        .filter(admin -> admin.getKey().toString().equals(action.subjectId()))
        .map(Map.Entry::getValue)
        .findFirst()
        .orElse(action.subjectId());
  }
}
