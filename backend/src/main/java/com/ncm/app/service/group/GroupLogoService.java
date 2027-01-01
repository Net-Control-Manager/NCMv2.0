package com.ncm.app.service.group;

import java.io.InputStream;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/** What Users do with the logos of their own Groups (spec A3.2 AC7, AC8). */
@Service
@RequiredArgsConstructor
public class GroupLogoService {

  private final GroupAccessService groupAccessService;
  private final GroupLogoImages groupLogoImages;
  private final LogoQueue logoQueue;
  private final GroupRecordService groupRecordService;

  /** Has no transaction, because reading and reducing the picture takes time. */
  @PreAuthorize("@accessRules.user()")
  public void changeLogo(UUID groupId, InputStream file) {
    groupAccessService.requireManager(groupId);
    byte[] logo = logoQueue.makeInTurn(() -> groupLogoImages.toLogo(file));
    groupRecordService.saveLogo(groupId, logo);
  }

  /** Always a PNG that NCM itself made. */
  @PreAuthorize("@accessRules.user()")
  public byte[] getLogo(UUID groupId) {
    groupAccessService.requireManager(groupId);
    return groupRecordService.getLogo(groupId);
  }
}
