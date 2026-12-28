package com.ncm.app.service;

import com.ncm.app.dto.SystemInfoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SystemInfoService {

  private static final String APPLICATION_NAME = "NCM";

  private final BuildProperties buildProperties;

  /** Reports the application name and the running build's version (spec A1 §3.2). */
  public SystemInfoResponse getSystemInfo() {
    return new SystemInfoResponse(APPLICATION_NAME, buildProperties.getVersion());
  }
}
