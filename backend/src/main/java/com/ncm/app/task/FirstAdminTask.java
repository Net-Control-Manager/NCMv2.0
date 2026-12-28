package com.ncm.app.task;

import com.ncm.app.service.account.FirstAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Runs once, when the backend starts. An error here stops the backend. The migrate step never runs
 * it, because that step doesn't start the app (decision 0002).
 */
@Component
@RequiredArgsConstructor
class FirstAdminTask implements ApplicationRunner {

  private final FirstAdminService firstAdminService;

  @Override
  public void run(ApplicationArguments arguments) {
    firstAdminService.createIfNoAdminExists();
  }
}
