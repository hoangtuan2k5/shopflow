package dev.hoangtuan.shopflow.integration.ai;

import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.springframework.core.io.Resource;

/** Selects concise domain knowledge sections relevant to a shopping question. */
public final class ChatKnowledgeBase {
  private static final int MAX_SECTIONS = 2;

  private record Section(String title, List<String> keywords, String body) {}

  private final List<Section> sections;

  public ChatKnowledgeBase(Resource resource) throws IOException {
    this.sections = parse(resource.getContentAsString(StandardCharsets.UTF_8));
  }

  public String select(ChatRequest request) {
    if (sections.isEmpty() || request == null) return "";
    var combined = new StringBuilder();
    if (request.history() != null) {
      request.history().stream()
          .filter(m -> "user".equals(m.role()) && m.content() != null)
          .forEach(m -> combined.append(' ').append(m.content()));
    }
    if (request.question() != null) combined.append(' ').append(request.question());
    String text = " " + normalize(combined.toString()) + " ";
    if (text.isBlank()) return "";

    record Scored(Section section, int score, int order) {}
    var ranked = new ArrayList<Scored>();
    for (int i = 0; i < sections.size(); i++) {
      Section section = sections.get(i);
      int score = 0;
      for (String keyword : section.keywords()) {
        if (!keyword.isEmpty() && text.contains(" " + keyword + " ")) score++;
      }
      if (score > 0) ranked.add(new Scored(section, score, i));
    }
    ranked.sort(Comparator.comparingInt(Scored::score).reversed().thenComparingInt(Scored::order));
    return ranked.stream()
        .limit(MAX_SECTIONS)
        .map(s -> s.section().title() + "\n" + s.section().body())
        .collect(Collectors.joining("\n\n"));
  }

  private static List<Section> parse(String markdown) {
    var result = new ArrayList<Section>();
    String title = null;
    List<String> keywords = List.of();
    var body = new StringBuilder();
    for (String line : markdown.split("\\R")) {
      if (line.startsWith("## ")) {
        if (title != null && !body.isEmpty()) {
          result.add(new Section(title, keywords, body.toString().strip()));
        }
        title = line.substring(3).strip();
        keywords = List.of();
        body.setLength(0);
      } else if (title != null && line.startsWith("Keywords:")) {
        keywords =
            Arrays.stream(line.substring("Keywords:".length()).split(","))
                .map(ChatKnowledgeBase::normalize)
                .filter(k -> !k.isEmpty())
                .toList();
      } else if (title != null) {
        body.append(line).append('\n');
      }
    }
    if (title != null && !body.isEmpty()) {
      result.add(new Section(title, keywords, body.toString().strip()));
    }
    return List.copyOf(result);
  }

  static String normalize(String text) {
    return Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
        .replaceAll("\\p{M}", "")
        .replace('đ', 'd')
        .replace("m²", " m2 ")
        .replaceAll("(\\d)m2\\b", "$1 m2")
        .replaceAll("[^a-z0-9]+", " ")
        .strip();
  }
}
