package dev.hoangtuan.shopflow.integration.ai;

import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import dev.hoangtuan.shopflow.exception.chat.ChatUnavailableException;
import dev.hoangtuan.shopflow.model.chat.ModelReply;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

@Component
public class NineRouterClient {
  private static final Pattern MONEY =
      Pattern.compile(
          "(?U)(?<!đánh\\s)\\bgiá\\s*(?:là|khoảng|chỉ|:)?\\s*\\d+(?:[.,]\\d+)*(?:k\\b|\\b)"
              + "|(?<!\\d)\\d{1,3}(?:[.,\\p{Zs}]\\d{3})++(?!\\d|\\s*(?:m[²³]?|cm|mm|kg|g|w|kw|hz|pa|l|rpm|ion|mah|db|µm|um|giờ|phút|ngày|tháng|năm|lần)\\b)"
              + "|(?<!\\d)(?![248](?-i:K)\\b)\\d[\\d\\s.,]*+(?:₫|\\$|(?:đ|đồng|vnd|vnđ|usd|triệu|củ|tr|k|nghìn|ngàn|million|thousand)(?!\\p{L}))"
              + "|(?:\\$|₫|vnd|vnđ|usd)\\s*\\d",
          Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

  private static final String REMINDER =
      "Danh sách đã được lọc đúng ngân sách của khách. Khách đã thấy câu chào và câu báo chờ, nên đi"
          + " thẳng vào nội dung tư vấn, không nhắc lại câu hỏi. Luôn viết ít nhất một câu trả lời"
          + " khách bằng tiếng Việt trước, xưng \"em\", gọi khách là \"mình\", không dùng \"bạn\", không"
          + " viết ID, priceRank hay số tiền, rồi kết thúc bằng dòng IDS.";
  // The model sometimes puts the footer on the last line of the reply.
  private static final Pattern FOOTER = Pattern.compile("(?<!\\S)IDS:");
  private static final Pattern IDS = Pattern.compile("\\s*(\\d{1,18}(?:\\s*,\\s*\\d{1,18})*)?\\s*");
  private static final String ID = "\\b(?:productIds?|id)\\b\\s*[:#=]?\\s*";
  private static final Pattern ID_NOTE =
      Pattern.compile(
          "(?iU)\\s*\\(\\s*"
              + ID
              + "\\d+(?:\\s*,\\s*\\d+)*\\s*\\)|"
              + ID
              + "\\d+(?:\\s*,\\s*\\d+)*\\s*");
  private static final Pattern UNFINISHED =
      Pattern.compile("(?iU)(?:\\s*\\([^)\\n]*|" + ID + "|(?:\\d[\\d\\s.,]*)?\\S*)$");

  private final String baseUrl;
  private final String key;
  private final String prompt;
  private final ChatKnowledgeBase knowledge;
  private final JsonMapper json =
      JsonMapper.builder()
          .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
          .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
          .build();

  public NineRouterClient(
      @Value("${shopflow.router.base-url}") String baseUrl,
      @Value("${shopflow.router.api-key}") String key,
      @Value("classpath:chat-system-prompt.txt") Resource prompt)
      throws java.io.IOException {
    this.baseUrl = baseUrl;
    this.key = key;
    this.prompt = prompt.getContentAsString(StandardCharsets.UTF_8);
    this.knowledge =
        new ChatKnowledgeBase(
            new org.springframework.core.io.ClassPathResource("chat-knowledge-base.md"));
  }

  public void requireKey() {
    if (key.isBlank()) throw new ChatUnavailableException();
  }

  public ModelReply generate(
      String model,
      ChatRequest request,
      List<?> candidates,
      Duration timeout,
      Consumer<String> onText) {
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
        candidates,
        onText);
  }

  public ModelReply generate(
      RestClient client,
      String model,
      ChatRequest request,
      List<?> candidates,
      Consumer<String> onText) {
    try {
      // Keep the question last; Map.of order changes between restarts.
      var data = new LinkedHashMap<String, Object>();
      String domainKnowledge = knowledge.select(request);
      if (!domainKnowledge.isEmpty()) data.put("DOMAIN_KNOWLEDGE", domainKnowledge);
      data.put("CATALOG_CANDIDATES", candidates);
      data.put("HISTORY", request.history());
      data.put("QUESTION", request.question());
      var input = json.writeValueAsString(data) + "\n\n" + REMINDER;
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
              3072,
              "reasoning_effort",
              "none",
              "stream",
              true);
      return client
          .post()
          .uri("/chat/completions")
          .body(body)
          .exchange(
              (sent, response) -> {
                if (!response.getStatusCode().is2xxSuccessful())
                  throw new ChatUnavailableException();
                return read(response.getBody(), onText);
              });
    } catch (RuntimeException e) {
      // Never surface upstream bodies, request content or credentials in public errors.
      throw new ChatUnavailableException();
    }
  }

  private ModelReply read(InputStream body, Consumer<String> onText) throws IOException {
    var lines = new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8));
    var text = new StringBuilder();
    String finish = null;
    int sent = 0;
    for (String line; (line = lines.readLine()) != null; ) {
      if (!line.startsWith("data:") || line.endsWith("[DONE]")) continue;
      var choices = json.readValue(line.substring(5), Generation.class).choices();
      if (choices == null || choices.isEmpty()) continue;
      var choice = choices.getFirst();
      if (choice.finish_reason() != null) finish = choice.finish_reason();
      if (choice.delta() == null || choice.delta().content() == null) continue;
      text.append(choice.delta().content());
      // Hold the unfinished word, amount or bracket so an ID or price is caught before it is sent.
      String clean = ID_NOTE.matcher(text).replaceAll("");
      String ready = FOOTER.split(UNFINISHED.matcher(clean).replaceFirst(""), 2)[0].stripTrailing();
      if (ready.length() <= sent) continue;
      validate(ready);
      onText.accept(ready.substring(sent));
      sent = ready.length();
    }
    var parts = FOOTER.split(text, 2);
    var ids = parts.length == 2 ? IDS.matcher(parts[1]) : null;
    if (!"stop".equals(finish) || ids == null || !ids.matches())
      throw new ChatUnavailableException();
    String reply = ID_NOTE.matcher(parts[0]).replaceAll("").stripTrailing();
    validate(reply);
    if (reply.length() > sent) onText.accept(reply.substring(sent));
    return new ModelReply(
        reply.strip(),
        ids.group(1) == null
            ? List.of()
            : Arrays.stream(ids.group(1).split("\\D+")).map(Long::valueOf).distinct().toList());
  }

  private void validate(String reply) {
    if (reply.length() > 4000
        || MONEY.matcher(reply).find()
        || reply.matches("(?isu).*\\b(?:productIds?|id)\\s*[:#=]?\\s*\\d+.*")
        || reply.contains(key)) throw new ChatUnavailableException();
  }

  private record Generation(List<Choice> choices) {}

  private record Choice(String finish_reason, Delta delta) {}

  private record Delta(String content) {}
}
