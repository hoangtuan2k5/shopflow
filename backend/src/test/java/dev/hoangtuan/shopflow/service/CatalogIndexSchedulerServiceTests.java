package dev.hoangtuan.shopflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dev.hoangtuan.shopflow.dto.search.CatalogIndexAdminDto;
import dev.hoangtuan.shopflow.dto.search.IndexResult;
import dev.hoangtuan.shopflow.model.search.ProductText;
import dev.hoangtuan.shopflow.repository.jdbc.CatalogIndexStateRepository;
import dev.hoangtuan.shopflow.repository.jdbc.CatalogIndexStateRepository.RunRow;
import dev.hoangtuan.shopflow.repository.jdbc.CatalogIndexStateRepository.SettingsRow;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class CatalogIndexSchedulerServiceTests {
  CatalogIndexService indexService = mock(CatalogIndexService.class);
  CatalogIndexStateRepository stateRepository = mock(CatalogIndexStateRepository.class);
  JsonMapper json = JsonMapper.builder().build();
  CatalogIndexSchedulerService scheduler =
      new CatalogIndexSchedulerService(indexService, stateRepository, json);

  @Test
  void detectsAddedModifiedAndRemovedProducts() {
    var original = List.of(new ProductText(1, "A", "one"), new ProductText(2, "B", "two"));
    when(indexService.activeProducts()).thenReturn(original);
    when(indexService.dimensions()).thenReturn(768);
    when(indexService.index(anyInt(), any())).thenReturn(new IndexResult(2, 0, 768));
    when(stateRepository.findSettings())
        .thenReturn(new SettingsRow(null, null, null, null, null, 0, Instant.now()));
    when(stateRepository.createRun(eq("MANUAL"), eq(2), eq(768), eq("PREPARING"))).thenReturn(1L);

    scheduler.runSync();

    var captor = org.mockito.ArgumentCaptor.forClass(String.class);
    org.mockito.Mockito.verify(stateRepository)
        .recordSuccessfulIndex(any(), any(), captor.capture());
    org.mockito.Mockito.verify(stateRepository).completeRun(1L, 2, 2, 0, 768);
    String snapshot = captor.getValue();

    assertThat(scheduler.countPendingChanges(original, snapshot)).isZero();
    assertThat(
            scheduler.countPendingChanges(
                List.of(new ProductText(1, "A updated", "one"), new ProductText(3, "C", "three")),
                snapshot))
        .isEqualTo(3);
  }

  @Test
  void rejectsConcurrentSyncAndAsyncRuns() throws Exception {
    when(indexService.activeProducts()).thenReturn(List.of(new ProductText(1, "Levoit", "spec")));
    when(indexService.dimensions()).thenReturn(768);
    when(stateRepository.createRun(eq("MANUAL"), eq(1), eq(768), eq("PREPARING"))).thenReturn(9L);
    when(stateRepository.findRunById(9L))
        .thenReturn(
            new RunRow(
                9L,
                "MANUAL",
                "RUNNING",
                1,
                0,
                0,
                0,
                768,
                "PREPARING",
                null,
                null,
                Instant.now(),
                null));
    when(stateRepository.findSettings())
        .thenReturn(new SettingsRow(1, 5, null, null, null, 0, Instant.now()));
    var started = new java.util.concurrent.CountDownLatch(1);
    var release = new java.util.concurrent.CountDownLatch(1);
    when(indexService.index(anyInt(), any()))
        .thenAnswer(
            inv -> {
              started.countDown();
              release.await(5, java.util.concurrent.TimeUnit.SECONDS);
              return new IndexResult(1, 0, 768);
            });

    scheduler.startRun("MANUAL");
    assertThat(started.await(5, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
    try {
      assertThatThrownBy(() -> scheduler.runSync())
          .isInstanceOf(IllegalStateException.class)
          .hasMessageContaining("already in progress");
      assertThatThrownBy(() -> scheduler.startRun("MANUAL"))
          .isInstanceOf(IllegalStateException.class)
          .hasMessageContaining("already in progress");
    } finally {
      release.countDown();
    }

    long deadline = System.currentTimeMillis() + 3000;
    while (System.currentTimeMillis() < deadline) {
      try {
        org.mockito.Mockito.verify(stateRepository).completeRun(9L, 1, 1, 0, 768);
        return;
      } catch (AssertionError notYet) {
        Thread.sleep(20);
      }
    }
    org.mockito.Mockito.verify(stateRepository).completeRun(9L, 1, 1, 0, 768);
  }

  @Test
  void rejectsOutOfRangeScheduleSettings() {
    assertThatThrownBy(
            () -> scheduler.updateSchedule(new CatalogIndexAdminDto.ScheduleRequest(0, null)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () -> scheduler.updateSchedule(new CatalogIndexAdminDto.ScheduleRequest(31, null)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () -> scheduler.updateSchedule(new CatalogIndexAdminDto.ScheduleRequest(null, 0)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void startsAsyncRunAndReportsCompletion() throws Exception {
    when(indexService.activeProducts()).thenReturn(List.of(new ProductText(1, "Levoit", "spec")));
    when(indexService.dimensions()).thenReturn(768);
    when(stateRepository.createRun(eq("MANUAL"), eq(1), eq(768), eq("PREPARING"))).thenReturn(7L);
    when(stateRepository.findRunById(7L))
        .thenReturn(
            new RunRow(
                7L,
                "MANUAL",
                "RUNNING",
                1,
                0,
                0,
                0,
                768,
                "PREPARING",
                null,
                null,
                Instant.now(),
                null));
    when(stateRepository.findSettings())
        .thenReturn(new SettingsRow(1, 5, null, null, null, 0, Instant.now()));
    when(indexService.index(anyInt(), any()))
        .thenAnswer(
            inv -> {
              CatalogIndexService.ProgressListener listener = inv.getArgument(1);
              listener.onProgress(1, 1, "EMBEDDING", "Levoit");
              return new IndexResult(1, 0, 768);
            });

    var started = scheduler.startRun("MANUAL");
    assertThat(started.id()).isEqualTo(7L);
    assertThat(started.status()).isEqualTo("RUNNING");

    long deadline = System.currentTimeMillis() + 3000;
    while (System.currentTimeMillis() < deadline) {
      try {
        org.mockito.Mockito.verify(stateRepository).completeRun(7L, 1, 1, 0, 768);
        return;
      } catch (AssertionError notYet) {
        Thread.sleep(20);
      }
    }
    org.mockito.Mockito.verify(stateRepository).completeRun(7L, 1, 1, 0, 768);
  }
}
