package com.ncm.app.service.group;

import java.io.InputStream;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What Users do with the logos of their own Groups (spec A3.2 AC7, AC8, A3.3 AC2). */
@Service
@RequiredArgsConstructor
public class GroupLogoService {

  private final GroupAccessService groupAccessService;
  private final GroupLogoImages groupLogoImages;
  private final LogoQueue logoQueue;
  private final GroupService groupService;
  private final GroupRecordService groupRecordService;

  /**
   * Has no transaction, because reading and reducing the picture takes time.
   *
   * @param seenVersion of the logo that it replaces, or null if there was none (A3.3 AC6)
   */
  @PreAuthorize("@accessRules.user()")
  public void changeLogo(UUID groupId, InputStream file, UUID seenVersion) {
    groupAccessService.requireManager(groupId);
    byte[] logo = logoQueue.makeInTurn(() -> groupLogoImages.toLogo(file));
    groupService.saveLogo(groupId, logo, seenVersion);
  }

  @PreAuthorize("@accessRules.user()")
  @Transactional
  public void removeLogo(UUID groupId, UUID seenVersion) {
    groupAccessService.lockAsManager(groupId);
    groupRecordService.removeLogo(groupId, seenVersion);
  }

  /** Always a PNG that NCM itself made. */
  @PreAuthorize("@accessRules.user()")
  public byte[] getLogo(UUID groupId) {
    groupAccessService.requireManager(groupId);
    return groupRecordService.getLogo(groupId);
  }
}
