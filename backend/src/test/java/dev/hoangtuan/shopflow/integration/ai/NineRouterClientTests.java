package dev.hoangtuan.shopflow.integration.ai;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import dev.hoangtuan.shopflow.exception.chat.ChatUnavailableException;
import dev.hoangtuan.shopflow.model.chat.ModelReply;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class NineRouterClientTests {
  private final NineRouterClient client =
      new NineRouterClient(
          "https://router.invalid/v1", "test-key", new ClassPathResource("chat-system-prompt.txt"));

  NineRouterClientTests() throws Exception {}

  private String response(String reply, Object ids, String finish) {
    var json = new JsonMapper();
    var content = json.writeValueAsString(Map.of("reply", reply, "productIds", ids));
    return json.writeValueAsString(
        Map.of(
            "id", "chatcmpl-test",
            "object", "chat.completion",
            "model", "test-model",
            "usage", Map.of("total_tokens", 42),
            "choices",
                List.of(
                    Map.of(
                        "index",
                        0,
                        "finish_reason",
                        finish,
                        "message",
                        Map.of("role", "assistant", "content", content)))));
  }

  @Test
  void sendsOpenAiRequestAndParsesReply() {
    var builder =
        RestClient.builder()
            .baseUrl("https://router.invalid/v1")
            .defaultHeader("Authorization", "Bearer test-key");
    var server = MockRestServiceServer.bindTo(builder).build();
    server
        .expect(requestTo("https://router.invalid/v1/chat/completions"))
        .andExpect(header("Authorization", "Bearer test-key"))
        .andExpect(jsonPath("$.model").value("nim/nvidia/nemotron-3-ultra-550b-a55b"))
        .andExpect(jsonPath("$.messages[0].role").value("system"))
        .andExpect(jsonPath("$.messages[1].role").value("user"))
        .andExpect(jsonPath("$.response_format.type").value("json_object"))
        .andRespond(withSuccess(response("hello", List.of(1), "stop"), MediaType.APPLICATION_JSON));
    assertThat(
            client.generate(
                builder.build(),
                "nim/nvidia/nemotron-3-ultra-550b-a55b",
                new ChatRequest("hello", List.of()),
                List.of()))
        .isEqualTo(new ModelReply("hello", List.of(1L)));
    server.verify();
  }

  @Test
  void rejectsInvalidOutputPricesAndTruncatedReplies() {
    for (String body :
        List.of(
            "{}",
            response("hello", List.of(1.5), "stop"),
            response("hello", List.of(1), "length"),
            response("Giá 2 triệu", List.of(), "stop"))) {
      var builder = RestClient.builder().baseUrl("https://router.invalid/v1");
      var server = MockRestServiceServer.bindTo(builder).build();
      server.expect(anything()).andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
      assertThatThrownBy(
              () ->
                  client.generate(
                      builder.build(), "model", new ChatRequest("filter", List.of()), List.of()))
          .isInstanceOf(ChatUnavailableException.class);
      server.verify();
    }
  }

  @Test
  void enforcesTimeoutAndBearerOnRealHttpRequest() throws Exception {
    var server =
        com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
    var auth = new java.util.concurrent.atomic.AtomicReference<String>();
    server.createContext(
        "/chat/completions",
        exchange -> {
          auth.set(exchange.getRequestHeaders().getFirst("Authorization"));
          try {
            Thread.sleep(400);
          } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
          }
          exchange.close();
        });
    server.start();
    try {
      var local =
          new NineRouterClient(
              "http://127.0.0.1:" + server.getAddress().getPort(),
              "test-key",
              new ClassPathResource("chat-system-prompt.txt"));
      assertThatThrownBy(
              () ->
                  local.generate(
                      "model",
                      new ChatRequest("filter", List.of()),
                      List.of(),
                      Duration.ofMillis(150)))
          .isInstanceOf(ChatUnavailableException.class);
      assertThat(auth.get()).isEqualTo("Bearer test-key");
    } finally {
      server.stop(0);
    }
  }
}
