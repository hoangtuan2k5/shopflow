package dev.hoangtuan.shopflow.dto.search;

import java.time.Instant;
import java.util.List;

public final class CatalogIndexAdminDto {
  private CatalogIndexAdminDto() {}

  public record ScheduleRequest(Integer intervalDays, Integer productChangeThreshold) {}

  public record Settings(
      Integer intervalDays,
      Integer productChangeThreshold,
      Instant lastIndexedAt,
      Instant nextRunAt,
      int pendingProductChanges,
      Instant updatedAt) {}

  public record RunSummary(
      Long id,
      String triggerType,
      String status,
      int totalProducts,
      int processedProducts,
      int indexedCount,
      int removedCount,
      int dimensions,
      String currentStep,
      String currentProductName,
      String errorMessage,
      Instant startedAt,
      Instant finishedAt) {}

  public record StatusResponse(
      Settings settings,
      int activeProductCount,
      int pendingChanges,
      boolean running,
      RunSummary currentRun,
      List<RunSummary> recentRuns) {}
}
