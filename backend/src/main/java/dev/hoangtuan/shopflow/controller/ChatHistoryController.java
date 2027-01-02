package dev.hoangtuan.shopflow.controller;

import dev.hoangtuan.shopflow.dto.chat.ChatHistoryDto;
import dev.hoangtuan.shopflow.service.ChatHistoryService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/chat-history")
public class ChatHistoryController {
  private final ChatHistoryService service;

  ChatHistoryController(ChatHistoryService service) {
    this.service = service;
  }

  @GetMapping
  ChatHistoryDto.ConversationPage list(
      @RequestParam(defaultValue = "") String q,
      @RequestParam(defaultValue = "50") int limit,
      @RequestParam(defaultValue = "0") int offset) {
    return service.list(q, limit, offset);
  }

  @GetMapping("/{conversationId}")
  ChatHistoryDto.ConversationDetail detail(@PathVariable String conversationId) {
    return service.detail(conversationId);
  }

  @GetMapping("/export")
  ResponseEntity<byte[]> export(
      @RequestParam(defaultValue = "md") String format,
      @RequestParam(required = false) String conversationId) {
    var file = service.export(format, conversationId);
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(file.contentType()))
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment().filename(file.filename()).build().toString())
        .body(file.bytes());
  }
}
