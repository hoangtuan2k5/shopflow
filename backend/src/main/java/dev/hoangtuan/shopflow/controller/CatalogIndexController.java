package dev.hoangtuan.shopflow.controller;

import dev.hoangtuan.shopflow.dto.search.CatalogIndexAdminDto;
import dev.hoangtuan.shopflow.dto.search.IndexResult;
import dev.hoangtuan.shopflow.dto.search.SearchResult;
import dev.hoangtuan.shopflow.service.CatalogIndexSchedulerService;
import dev.hoangtuan.shopflow.service.CatalogIndexService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CatalogIndexController {
  private final CatalogIndexService service;
  private final CatalogIndexSchedulerService scheduler;

  CatalogIndexController(CatalogIndexService service, CatalogIndexSchedulerService scheduler) {
    this.service = service;
    this.scheduler = scheduler;
  }

  @PostMapping("/catalog-index")
  IndexResult index() {
    return scheduler.runSync();
  }

  @GetMapping("/catalog-index/status")
  CatalogIndexAdminDto.StatusResponse status() {
    return scheduler.getStatus();
  }

  @PutMapping("/catalog-index/schedule")
  CatalogIndexAdminDto.StatusResponse updateSchedule(
      @RequestBody CatalogIndexAdminDto.ScheduleRequest request) {
    return scheduler.updateSchedule(request);
  }

  @PostMapping("/catalog-index/runs")
  @ResponseStatus(HttpStatus.ACCEPTED)
  CatalogIndexAdminDto.RunSummary startRun() {
    return scheduler.startRun("MANUAL");
  }

  @GetMapping("/catalog-index/search")
  List<SearchResult> search(@RequestParam String q, @RequestParam(defaultValue = "5") int limit) {
    if (q.isBlank() || limit < 1 || limit > 20) {
      throw new IllegalArgumentException("q must be nonblank and limit must be between 1 and 20");
    }
    return service.search(q.trim(), limit);
  }
}
