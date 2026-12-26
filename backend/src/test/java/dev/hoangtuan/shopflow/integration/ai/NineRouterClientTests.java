package dev.hoangtuan.shopflow.integration.ai;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import dev.hoangtuan.shopflow.exception.chat.ChatUnavailableException;
import dev.hoangtuan.shopflow.model.chat.ModelReply;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

  private String response(String text, String finish) {
    var json = new JsonMapper();
    var body = new StringBuilder(": keep-alive\n\n");
    // One character per event is the worst case for amounts split across chunks.
    text.codePoints()
        .mapToObj(Character::toString)
        .forEach(
            part ->
                body.append("data: ")
                    .append(
                        json.writeValueAsString(
                            Map.of("choices", List.of(Map.of("delta", Map.of("content", part))))))
                    .append("\n\n"));
    return body.append("data: {\"choices\":[{\"delta\":{},\"finish_reason\":\"")
        .append(finish)
        .append("\"}]}\n\ndata: {\"choices\":[]}\n\ndata: [DONE]\n\n")
        .toString();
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
        .andExpect(jsonPath("$.model").value("nim/nvidia/nemotron-3-nano-omni-30b-a3b-reasoning"))
        .andExpect(jsonPath("$.reasoning_effort").value("none"))
        .andExpect(jsonPath("$.stream").value(true))
        .andExpect(jsonPath("$.max_tokens").value(3072))
        .andExpect(jsonPath("$.temperature").value(0.2))
        .andExpect(jsonPath("$.messages[0].role").value("system"))
        .andExpect(jsonPath("$.messages[1].role").value("user"))
        .andRespond(
            withSuccess(
                response(
                    "Màn hình 4K, 2K. Lưu lượng 1.000 m³/h. Đánh giá 5 sao. Dùng được 2.000 giờ."
                        + "\n\nIDS: 1, 1,\n3",
                    "stop"),
                MediaType.TEXT_EVENT_STREAM));
    var chunks = new ArrayList<String>();
    assertThat(
            client.generate(
                builder.build(),
                "nim/nvidia/nemotron-3-nano-omni-30b-a3b-reasoning",
                new ChatRequest("hello", List.of()),
                List.of(),
                chunks::add))
        .isEqualTo(
            new ModelReply(
                "Màn hình 4K, 2K. Lưu lượng 1.000 m³/h. Đánh giá 5 sao. Dùng được 2.000 giờ.",
                List.of(1L, 3L)));
    assertThat(chunks)
        .hasSizeGreaterThan(5)
        .contains(" 1.000 m³/h.")
        .noneMatch(chunk -> chunk.contains("IDS"));
    assertThat(String.join("", chunks))
        .isEqualTo("Màn hình 4K, 2K. Lưu lượng 1.000 m³/h. Đánh giá 5 sao. Dùng được 2.000 giờ.");
    server.verify();
  }

  @ParameterizedTest
  @CsvSource({
    "'Winix C535 (id: 96) và A231 (ID 90, 91) (lọc HEPA) hợp phòng ngủ.','Winix C535 và A231 (lọc HEPA) hợp phòng ngủ.'",
    "'Có 2 mẫu: ID 113 (Filter C) và id: 112 (Filter A).','Có 2 mẫu: (Filter C) và (Filter A).'",
    "'Trong danh sách, productId 96 phù hợp.','Trong danh sách, phù hợp.'"
  })
  void removesIdsBeforeSendingText(String text, String expected) {
    for (String footer : List.of("\nIDS: 96", " IDS: 96")) {
      var builder = RestClient.builder().baseUrl("https://router.invalid/v1");
      var server = MockRestServiceServer.bindTo(builder).build();
      server
          .expect(anything())
          .andRespond(withSuccess(response(text + footer, "stop"), MediaType.TEXT_EVENT_STREAM));
      var sent = new StringBuilder();
      var reply =
          client.generate(
              builder.build(),
              "model",
              new ChatRequest("filter", List.of()),
              List.of(),
              sent::append);
      assertThat(reply).isEqualTo(new ModelReply(expected, List.of(96L)));
      assertThat(sent).hasToString(expected);
    }
  }

  @Test
  void rejectsInvalidOutputPricesAndTruncatedReplies() {
    for (String body :
        List.of(
            "{}",
            response("hello", "stop"),
            response("hello\nIDS: abc", "stop"),
            response("Giá 3.500.000\nIDS:", "stop"),
            response("Giá 500\u00a0₫\nIDS:", "stop"),
            response("Giá 3.500.000\u202f₫\nIDS:", "stop"),
            response("Giá chỉ 3500000\nIDS:", "stop"),
            response("Giá 3500000\nIDS:", "stop"),
            response("Giá 4K\nIDS:", "stop"),
            response("Giá 500K\nIDS:", "stop"),
            response("Giá 4 củ\nIDS:", "stop"),
            response("Giá 4tr\nIDS:", "stop"),
            response("Giá 500k\nIDS:", "stop"),
            response("Giá 500 nghìn\nIDS:", "stop"),
            response("Giá 500 ngàn\nIDS:", "stop"),
            response("Giá 3.500.000 VNĐ\nIDS:", "stop"),
            response("Giá 500 VND\nIDS:", "stop"),
            response("Giá 500₫\nIDS:", "stop"),
            response("hello\nIDS: 1", "length"),
            response("Giá 2 triệu\nIDS:", "stop"))) {
      var sent = new StringBuilder();
      var builder = RestClient.builder().baseUrl("https://router.invalid/v1");
      var server = MockRestServiceServer.bindTo(builder).build();
      server.expect(anything()).andRespond(withSuccess(body, MediaType.TEXT_EVENT_STREAM));
      assertThatThrownBy(
              () ->
                  client.generate(
                      builder.build(),
                      "model",
                      new ChatRequest("filter", List.of()),
                      List.of(),
                      sent::append))
          .isInstanceOf(ChatUnavailableException.class);
      assertThat(sent.toString()).doesNotContainPattern("\\d");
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
                      Duration.ofMillis(150),
                      text -> {}))
          .isInstanceOf(ChatUnavailableException.class);
      assertThat(auth.get()).isEqualTo("Bearer test-key");
    } finally {
      server.stop(0);
    }
  }
}
