package com.ncm.app.service.group;

import com.ncm.app.dao.group.GroupClosingRepository;
import com.ncm.app.dao.group.GroupEntryRepository;
import com.ncm.app.dao.group.GroupPreambleRepository;
import com.ncm.app.dto.group.GroupTextRequest;
import com.ncm.app.dto.group.GroupTextResponse;
import com.ncm.app.dto.group.SeenGroupText;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.group.GroupClosing;
import com.ncm.app.model.group.GroupPreamble;
import com.ncm.app.model.group.GroupText;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.util.RichTexts;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The stored Preambles and Closings of Groups. Doesn't check who is calling: the services that use
 * it do. They also lock the Group before a change, so that two at the same time can't contradict
 * each other.
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
class GroupTextRecordService {

  /** Of each kind. Keeps the list small enough to be loaded with all texts. */
  private static final int MAX_TEXTS = 25;

  private final GroupPreambleRepository groupPreambleRepository;
  private final GroupClosingRepository groupClosingRepository;
  private final GroupTextMapper groupTextMapper;
  private final AdminActionService adminActionService;

  /** Sorted by name. */
  List<GroupTextResponse> findTexts(GroupTextKind kind, UUID groupId) {
    return repositoryOf(kind).findActiveOfGroup(groupId).stream()
        .map(groupTextMapper::toResponse)
        .toList();
  }

  GroupTextResponse createText(
      GroupTextKind kind, UUID groupId, UUID userId, GroupTextRequest request) {
    if (repositoryOf(kind).countActiveOfGroup(groupId) >= MAX_TEXTS) {
      throw new BusinessRuleException(
          "TOO_MANY_TEXTS",
          "A Group can have at most %d %ss.".formatted(MAX_TEXTS, kind.getLabel()));
    }
    String name = request.name().strip();
    String text = toStoredText(request.text());
    GroupText created =
        switch (kind) {
          case PREAMBLE ->
              groupPreambleRepository.save(new GroupPreamble(groupId, name, text, userId));
          case CLOSING ->
              groupClosingRepository.save(new GroupClosing(groupId, name, text, userId));
        };
    adminActionService.recordIfImpersonated(kind.getCreated(), created.getId());
    return groupTextMapper.toResponse(created);
  }

  GroupTextResponse changeText(
      GroupTextKind kind, UUID groupId, SeenGroupText seen, GroupTextRequest request) {
    GroupText text = findText(kind, groupId, seen);
    text.change(request.name().strip(), toStoredText(request.text()));
    repositoryOf(kind).flush();
    adminActionService.recordIfImpersonated(kind.getChanged(), seen.id());
    return groupTextMapper.toResponse(text);
  }

  void deleteText(GroupTextKind kind, UUID groupId, SeenGroupText seen) {
    findText(kind, groupId, seen).markDeleted();
    adminActionService.recordIfImpersonated(kind.getDeleted(), seen.id());
  }

  private GroupText findText(GroupTextKind kind, UUID groupId, SeenGroupText seen) {
    GroupText text =
        repositoryOf(kind)
            .findActiveOfGroupById(groupId, seen.id())
            .orElseThrow(() ->
                new NotFoundException(
                    "This %s doesn't exist any more.".formatted(kind.getLabel())));
    GroupVersions.requireUnchanged(text.getVersion(), seen.version());
    return text;
  }

  private GroupEntryRepository<? extends GroupText> repositoryOf(GroupTextKind kind) {
    return switch (kind) {
      case PREAMBLE -> groupPreambleRepository;
      case CLOSING -> groupClosingRepository;
    };
  }

  /** A3.5 AC4. Cleaning can make a text longer, so its length counts afterwards too. */
  private static String toStoredText(String html) {
    String text = RichTexts.clean(html);
    if (text.length() > GroupTextRequest.MAX_LENGTH) {
      throw new BusinessRuleException(
          "TEXT_TOO_LONG",
          "The text can have at most %,d characters, with its formatting."
              .formatted(GroupTextRequest.MAX_LENGTH));
    }
    if (!RichTexts.hasContent(text)) {
      throw new BusinessRuleException("TEXT_EMPTY", "Enter the text.");
    }
    return text;
  }
}
