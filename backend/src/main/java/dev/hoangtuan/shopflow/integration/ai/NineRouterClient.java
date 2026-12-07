package dev.hoangtuan.shopflow.integration.ai;

import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import dev.hoangtuan.shopflow.exception.chat.ChatUnavailableException;
import dev.hoangtuan.shopflow.model.chat.ModelReply;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

@Component
public class NineRouterClient {
  private static final java.util.regex.Pattern MONEY =
      java.util.regex.Pattern.compile(
          "(?:\\d[\\d\\s.,]*\\s*(?:₫|\\$|(?:đ|đồng|vnd|vnđ|usd|triệu|nghìn|ngàn|million|thousand)(?!\\p{L})))|(?:(?:\\$|vnd|vnđ|usd)\\s*\\d)",
          java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE);

  private final String baseUrl;
  private final String key;
  private final String prompt;
  private final JsonMapper json =
      JsonMapper.builder()
          .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
          .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
          .build();

  public NineRouterClient(
      @Value("${shopflow.router.base-url}") String baseUrl,
      @Value("${shopflow.router.api-key}") String key,
      @Value("classpath:chat-system-prompt.txt") Resource prompt)
      throws java.io.IOException {
    this.baseUrl = baseUrl;
    this.key = key;
    this.prompt = prompt.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
  }

  public void requireKey() {
    if (key.isBlank()) throw new ChatUnavailableException();
  }

  public ModelReply generate(
      String model, ChatRequest request, List<?> candidates, Duration timeout) {
    requireKey();
    var http =
        HttpClient.newBuilder()
            .connectTimeout(
                timeout.compareTo(Duration.ofSeconds(2)) < 0 ? timeout : Duration.ofSeconds(2))
            .build();
    var factory = new JdkClientHttpRequestFactory(http);
    factory.setReadTimeout(timeout);
    return generate(
        RestClient.builder()
            .baseUrl(baseUrl)
            .defaultHeader("Authorization", "Bearer " + key)
            .requestFactory(factory)
            .build(),
        model,
        request,
        candidates);
  }

  public ModelReply generate(
      RestClient client, String model, ChatRequest request, List<?> candidates) {
    try {
      var input =
          json.writeValueAsString(
              Map.of(
                  "QUESTION",
                  request.question(),
                  "HISTORY",
                  request.history(),
                  "CATALOG_CANDIDATES",
                  candidates));
      var body =
          Map.of(
              "model",
              model,
              "messages",
              List.of(
                  Map.of("role", "system", "content", prompt),
                  Map.of("role", "user", "content", input)),
              "temperature",
              0.2,
              "max_tokens",
              800,
              "stream",
              false,
              "response_format",
              Map.of("type", "json_object"));
      var response =
          client.post().uri("/chat/completions").body(body).retrieve().body(Generation.class);
      if (response == null || response.choices() == null || response.choices().isEmpty())
        throw new ChatUnavailableException();
      var choice = response.choices().getFirst();
      if (!"stop".equals(choice.finish_reason())
          || choice.message() == null
          || choice.message().content() == null) throw new ChatUnavailableException();
      String text = choice.message().content();
      var reply = json.readValue(text, ModelReply.class);
      if (reply.reply() == null
          || reply.reply().isBlank()
          || reply.reply().length() > 4000
          || MONEY.matcher(reply.reply()).find()
          || reply.productIds() == null
          || reply.productIds().size() > 20
          || reply.productIds().stream().anyMatch(id -> id == null || id <= 0))
        throw new ChatUnavailableException();
      return reply;
    } catch (RuntimeException e) {
      // Never surface upstream bodies, request content or credentials in public errors.
      throw new ChatUnavailableException();
    }
  }

  private record Generation(List<Choice> choices) {}

  private record Choice(String finish_reason, Message message) {}

  private record Message(String content) {}
}
