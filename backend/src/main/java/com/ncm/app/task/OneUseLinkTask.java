package com.ncm.app.task;

import com.ncm.app.service.account.OneUseLinkService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class OneUseLinkTask {

  private final OneUseLinkService oneUseLinkService;

  /** Every night at 03:20 server time. */
  @Scheduled(cron = "0 20 3 * * *")
  void deleteExpiredLinks() {
    oneUseLinkService.deleteExpiredLinks();
  }
}
