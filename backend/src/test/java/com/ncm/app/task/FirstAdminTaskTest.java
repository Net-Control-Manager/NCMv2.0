package com.ncm.app.task;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.ncm.app.service.account.FirstAdminService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

class FirstAdminTaskTest {

  private final FirstAdminService firstAdminService = mock(FirstAdminService.class);
  private final FirstAdminTask task = new FirstAdminTask(firstAdminService);

  @Test
  void AC1_createsTheFirstAdminAtStartup() {
    task.run(new DefaultApplicationArguments());

    verify(firstAdminService).createIfNoAdminExists();
  }

  /** Spring Boot stops the app when a runner throws. */
  @Test
  void AC1_passesAnErrorOnSoTheBackendStops() {
    doThrow(new IllegalStateException()).when(firstAdminService).createIfNoAdminExists();

    assertThatIllegalStateException().isThrownBy(() -> task.run(new DefaultApplicationArguments()));
  }
}
