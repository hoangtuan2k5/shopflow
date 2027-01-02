package dev.hoangtuan.shopflow.controller;

import dev.hoangtuan.shopflow.dto.catalog.ProductDto;
import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import dev.hoangtuan.shopflow.dto.chat.ChatResponse;
import dev.hoangtuan.shopflow.security.AccountPrincipal;
import dev.hoangtuan.shopflow.service.ChatHistoryService;
import dev.hoangtuan.shopflow.service.ChatQuotaGuard;
import dev.hoangtuan.shopflow.service.ChatService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

@RestController
public class ChatController {
  private final ChatService service;
  private final ChatHistoryService history;
  private final JsonMapper json;

  ChatController(ChatService service, ChatHistoryService history, JsonMapper json) {
    this.service = service;
    this.history = history;
    this.json = json;
  }

  @PostMapping("/chat/messages")
  ChatResponse send(
      @RequestBody ChatRequest request,
      @RequestHeader(value = "X-Chat-Conversation-Id", required = false) String conversationId,
      Authentication authentication) {
    if (request == null) throw new IllegalArgumentException();
    var validated = request.validated();
    Long userId = resolveUserId(authentication);
    try {
      var result = service.sendWithMeta(validated, text -> {});
      var response = result.response();
      history.recordTurn(
          conversationId,
          userId,
          validated.question(),
          response.reply(),
          result.replySource(),
          response.products().stream().map(ProductDto.ListItem::id).toList(),
          "COMPLETED",
          null);
      return response;
    } catch (RuntimeException e) {
      history.recordTurn(
          conversationId,
          userId,
          validated.question(),
          "",
          "ERROR",
          List.of(),
          "FAILED",
          e instanceof ChatQuotaGuard.LimitReached ? "QUOTA_EXCEEDED" : "UNAVAILABLE");
      throw e;
    }
  }

  /**
   * Stream reply text as JSON lines, ending with the complete {@link ChatResponse}.
   *
   * <p><b>Non-obvious behavior:</b> failures before the first line keep their HTTP status; later
   * failures end the stream with an {@code error} line.
   */
  @Hidden
  @PostMapping(value = "/chat/messages", produces = MediaType.APPLICATION_NDJSON_VALUE)
  void stream(
      @RequestBody ChatRequest request,
      @RequestHeader(value = "X-Chat-Conversation-Id", required = false) String conversationId,
      Authentication authentication,
      HttpServletResponse response) {
    if (request == null) throw new IllegalArgumentException();
    var validated = request.validated();
    Long userId = resolveUserId(authentication);
    try {
      var result = service.sendWithMeta(validated, text -> write(response, Map.of("delta", text)));
      var reply = result.response();
      history.recordTurn(
          conversationId,
          userId,
          validated.question(),
          reply.reply(),
          result.replySource(),
          reply.products().stream().map(ProductDto.ListItem::id).toList(),
          "COMPLETED",
          null);
      write(response, reply);
    } catch (RuntimeException e) {
      history.recordTurn(
          conversationId,
          userId,
          validated.question(),
          "",
          "ERROR",
          List.of(),
          "FAILED",
          e instanceof ChatQuotaGuard.LimitReached ? "QUOTA_EXCEEDED" : "UNAVAILABLE");
      if (!response.isCommitted()) throw e;
      write(response, Map.of("error", true));
    }
  }

  private Long resolveUserId(Authentication authentication) {
    if (authentication != null && authentication.getPrincipal() instanceof AccountPrincipal user) {
      return user.getUserId();
    }
    return null;
  }

  private void write(HttpServletResponse response, Object line) {
    try {
      response.setContentType(MediaType.APPLICATION_NDJSON_VALUE);
      response.setCharacterEncoding("UTF-8");
      response.getWriter().write(json.writeValueAsString(line) + "\n");
      response.flushBuffer();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
