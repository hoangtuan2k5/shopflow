package dev.hoangtuan.shopflow.service;

import dev.hoangtuan.shopflow.dto.search.CatalogIndexAdminDto;
import dev.hoangtuan.shopflow.dto.search.IndexResult;
import dev.hoangtuan.shopflow.model.search.ProductText;
import dev.hoangtuan.shopflow.repository.jdbc.CatalogIndexStateRepository;
import dev.hoangtuan.shopflow.repository.jdbc.CatalogIndexStateRepository.RunRow;
import dev.hoangtuan.shopflow.repository.jdbc.CatalogIndexStateRepository.SettingsRow;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Service
public class CatalogIndexSchedulerService {
  private static final Logger log = LoggerFactory.getLogger(CatalogIndexSchedulerService.class);
  private static final int ASYNC_PROGRESS_BATCH_SIZE = 5;
  private static final int RECENT_RUNS_LIMIT = 15;

  private final CatalogIndexService indexService;
  private final CatalogIndexStateRepository stateRepository;
  private final JsonMapper json;
  private final AtomicBoolean running = new AtomicBoolean(false);
  private final AtomicLong activeRunId = new AtomicLong(-1);

  public CatalogIndexSchedulerService(
      CatalogIndexService indexService,
      CatalogIndexStateRepository stateRepository,
      JsonMapper json) {
    this.indexService = indexService;
    this.stateRepository = stateRepository;
    this.json = json;
  }

  @PostConstruct
  void recoverInterruptedRuns() {
    try {
      stateRepository.markStaleRunningRunsFailed();
    } catch (RuntimeException e) {
      log.debug("Skipping stale index run recovery: {}", e.getMessage());
    }
  }

  public CatalogIndexAdminDto.StatusResponse getStatus() {
    SettingsRow settings = stateRepository.findSettings();
    List<ProductText> active = indexService.activeProducts();
    int pending = countPendingChanges(active, settings.lastIndexedHashes());
    if (pending != settings.pendingProductChanges()) {
      stateRepository.updatePendingChanges(pending);
    }
    List<RunRow> recent = stateRepository.findRecentRuns(RECENT_RUNS_LIMIT);
    RunRow current = null;
    long activeId = activeRunId.get();
    if (running.get() && activeId > 0) {
      current = stateRepository.findRunById(activeId);
    }
    if (current == null && !recent.isEmpty() && "RUNNING".equals(recent.getFirst().status())) {
      current = recent.getFirst();
    }
    return new CatalogIndexAdminDto.StatusResponse(
        new CatalogIndexAdminDto.Settings(
            settings.intervalDays(),
            settings.productChangeThreshold(),
            settings.lastIndexedAt(),
            settings.nextRunAt(),
            pending,
            settings.updatedAt()),
        active.size(),
        pending,
        running.get(),
        current == null ? null : toRunSummary(current),
        recent.stream().map(this::toRunSummary).toList());
  }

  public CatalogIndexAdminDto.StatusResponse updateSchedule(
      CatalogIndexAdminDto.ScheduleRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("Schedule settings are required");
    }
    Integer intervalDays = request.intervalDays();
    Integer threshold = request.productChangeThreshold();
    if (intervalDays != null && (intervalDays < 1 || intervalDays > 30)) {
      throw new IllegalArgumentException("intervalDays must be between 1 and 30");
    }
    if (threshold != null && (threshold < 1 || threshold > 10000)) {
      throw new IllegalArgumentException("productChangeThreshold must be between 1 and 10000");
    }
    SettingsRow current = stateRepository.findSettings();
    Instant base = current.lastIndexedAt() == null ? Instant.now() : current.lastIndexedAt();
    Instant nextRunAt = intervalDays == null ? null : nextAfter(base, intervalDays, Instant.now());
    stateRepository.saveSchedule(intervalDays, threshold, nextRunAt);
    return getStatus();
  }

  public CatalogIndexAdminDto.RunSummary startRun(String triggerType) {
    indexService.requireKey();
    if (!running.compareAndSet(false, true)) {
      throw new IllegalStateException("Catalog indexing is already in progress");
    }
    List<ProductText> snapshot = indexService.activeProducts();
    long runId;
    try {
      runId =
          stateRepository.createRun(
              triggerType, snapshot.size(), indexService.dimensions(), "PREPARING");
      activeRunId.set(runId);
    } catch (RuntimeException e) {
      running.set(false);
      activeRunId.set(-1);
      throw e;
    }
    Thread.startVirtualThread(() -> executeRun(runId, triggerType));
    return toRunSummary(stateRepository.findRunById(runId));
  }

  public IndexResult runSync() {
    indexService.requireKey();
    if (!running.compareAndSet(false, true)) {
      throw new IllegalStateException("Catalog indexing is already in progress");
    }
    long runId = -1;
    try {
      List<ProductText> snapshot = indexService.activeProducts();
      runId =
          stateRepository.createRun(
              "MANUAL", snapshot.size(), indexService.dimensions(), "PREPARING");
      activeRunId.set(runId);
      final long currentRunId = runId;
      IndexResult result =
          indexService.index(
              ASYNC_PROGRESS_BATCH_SIZE,
              (total, processed, step, productName) ->
                  stateRepository.updateRunProgress(
                      currentRunId, total, processed, step, productName));
      Instant now = Instant.now();
      SettingsRow settings = stateRepository.findSettings();
      Instant nextRunAt =
          settings.intervalDays() == null
              ? null
              : now.plus(Duration.ofDays(settings.intervalDays()));
      String hashesJson = serializeHashes(indexService.activeProducts());
      stateRepository.recordSuccessfulIndex(now, nextRunAt, hashesJson);
      stateRepository.completeRun(
          runId, result.indexed(), result.indexed(), result.removed(), result.dimensions());
      return result;
    } catch (RuntimeException e) {
      if (runId > 0) {
        String message = e.getMessage() == null ? "Indexing failed" : e.getMessage();
        stateRepository.failRun(runId, message);
      }
      throw e;
    } finally {
      running.set(false);
      activeRunId.set(-1);
    }
  }

  @Scheduled(fixedDelay = 60_000L, initialDelay = 30_000L)
  public void checkAutoRun() {
    if (running.get()) return;
    try {
      SettingsRow settings = stateRepository.findSettings();
      List<ProductText> active = indexService.activeProducts();
      int pending = countPendingChanges(active, settings.lastIndexedHashes());
      if (pending != settings.pendingProductChanges()) {
        stateRepository.updatePendingChanges(pending);
      }
      Instant now = Instant.now();
      if (settings.intervalDays() != null
          && settings.nextRunAt() != null
          && !now.isBefore(settings.nextRunAt())) {
        log.info(
            "Starting scheduled catalog vectorization (intervalDays={})", settings.intervalDays());
        startRun("SCHEDULE");
      } else if (settings.productChangeThreshold() != null
          && pending >= settings.productChangeThreshold()) {
        log.info(
            "Starting threshold-triggered catalog vectorization (pending={}, threshold={})",
            pending,
            settings.productChangeThreshold());
        startRun("PRODUCT_THRESHOLD");
      }
    } catch (RuntimeException e) {
      log.warn("Auto catalog vectorization skipped: {}", e.getMessage());
    }
  }

  private void executeRun(long runId, String triggerType) {
    try {
      IndexResult result =
          indexService.index(
              ASYNC_PROGRESS_BATCH_SIZE,
              (total, processed, step, productName) ->
                  stateRepository.updateRunProgress(runId, total, processed, step, productName));
      Instant now = Instant.now();
      SettingsRow settings = stateRepository.findSettings();
      Instant nextRunAt =
          settings.intervalDays() == null
              ? null
              : now.plus(Duration.ofDays(settings.intervalDays()));
      String hashesJson = serializeHashes(indexService.activeProducts());
      stateRepository.recordSuccessfulIndex(now, nextRunAt, hashesJson);
      stateRepository.completeRun(
          runId, result.indexed(), result.indexed(), result.removed(), result.dimensions());
      log.info(
          "Completed catalog vectorization run #{} ({}): indexed={}, removed={}",
          runId,
          triggerType,
          result.indexed(),
          result.removed());
    } catch (RuntimeException e) {
      String message = e.getMessage() == null ? "Indexing failed" : e.getMessage();
      stateRepository.failRun(runId, message);
      log.warn("Catalog vectorization run #{} ({}) failed: {}", runId, triggerType, message);
    } finally {
      running.set(false);
      activeRunId.set(-1);
    }
  }

  private Instant nextAfter(Instant base, int intervalDays, Instant now) {
    Instant candidate = base.plus(Duration.ofDays(intervalDays));
    if (candidate.isBefore(now)) {
      return now.plus(Duration.ofDays(intervalDays));
    }
    return candidate;
  }

  int countPendingChanges(List<ProductText> active, String lastHashesJson) {
    if (lastHashesJson == null || lastHashesJson.isBlank()) {
      return active.size();
    }
    Map<String, String> previous = parseHashes(lastHashesJson);
    Map<String, String> current = computeHashes(active);
    var allKeys = new HashSet<String>(previous.keySet());
    allKeys.addAll(current.keySet());
    int changes = 0;
    for (String key : allKeys) {
      if (!java.util.Objects.equals(previous.get(key), current.get(key))) {
        changes++;
      }
    }
    return changes;
  }

  private Map<String, String> computeHashes(List<ProductText> products) {
    var hashes = new LinkedHashMap<String, String>();
    for (ProductText p : products) {
      hashes.put(
          String.valueOf(p.id()),
          sha256(p.name() + "\n" + (p.description() == null ? "" : p.description())));
    }
    return hashes;
  }

  private String serializeHashes(List<ProductText> products) {
    return json.writeValueAsString(computeHashes(products));
  }

  private Map<String, String> parseHashes(String raw) {
    try {
      return json.readValue(raw, new TypeReference<LinkedHashMap<String, String>>() {});
    } catch (RuntimeException e) {
      return Map.of();
    }
  }

  private String sha256(String input) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      return HexFormat.of()
          .formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)))
          .substring(0, 16);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 unavailable", e);
    }
  }

  private CatalogIndexAdminDto.RunSummary toRunSummary(RunRow row) {
    return new CatalogIndexAdminDto.RunSummary(
        row.id(),
        row.triggerType(),
        row.status(),
        row.totalProducts(),
        row.processedProducts(),
        row.indexedCount(),
        row.removedCount(),
        row.dimensions(),
        row.currentStep(),
        row.currentProductName(),
        row.errorMessage(),
        row.startedAt(),
        row.finishedAt());
  }
}
