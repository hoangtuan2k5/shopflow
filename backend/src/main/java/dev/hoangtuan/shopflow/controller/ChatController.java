package dev.hoangtuan.shopflow.controller;

import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import dev.hoangtuan.shopflow.dto.chat.ChatResponse;
import dev.hoangtuan.shopflow.service.ChatService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

@RestController
public class ChatController {
  private final ChatService service;
  private final JsonMapper json;

  ChatController(ChatService service, JsonMapper json) {
    this.service = service;
    this.json = json;
  }

  @PostMapping("/chat/messages")
  ChatResponse send(@RequestBody ChatRequest request) {
    if (request == null) throw new IllegalArgumentException();
    return service.send(request.validated(), text -> {});
  }

  /**
   * Stream reply text as JSON lines, ending with the complete {@link ChatResponse}.
   *
   * <p><b>Non-obvious behavior:</b> failures before the first line keep their HTTP status; later
   * failures end the stream with an {@code error} line.
   */
  @Hidden
  @PostMapping(value = "/chat/messages", produces = MediaType.APPLICATION_NDJSON_VALUE)
  void stream(@RequestBody ChatRequest request, HttpServletResponse response) {
    if (request == null) throw new IllegalArgumentException();
    try {
      write(
          response,
          service.send(request.validated(), text -> write(response, Map.of("delta", text))));
    } catch (RuntimeException e) {
      if (!response.isCommitted()) throw e;
      write(response, Map.of("error", true));
    }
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
