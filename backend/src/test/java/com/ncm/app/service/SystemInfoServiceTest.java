package com.ncm.app.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ncm.app.dto.SystemInfoResponse;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.info.BuildProperties;

class SystemInfoServiceTest {

  @Test
  void reportsNameAndBuildVersion() {
    Properties build = new Properties();
    build.setProperty("version", "1.2.3");
    SystemInfoService service = new SystemInfoService(new BuildProperties(build));

    assertThat(service.getSystemInfo()).isEqualTo(new SystemInfoResponse("NCM", "1.2.3"));
  }
}
