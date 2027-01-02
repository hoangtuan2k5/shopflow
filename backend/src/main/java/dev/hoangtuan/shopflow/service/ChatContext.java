package dev.hoangtuan.shopflow.service;

import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

record ChatContext(
    String query, String category, BigDecimal minimum, BigDecimal maximum, boolean strict) {
  private static final Pattern REJECTED_TOPIC =
      Pattern.compile("(?iu)\\bkhông (?:cần|muốn|lấy|mua) [^,;.!?]*?(?: nữa\\b|[,;.!?])[,; ]*");
  private static final Pattern CLEAR_BUDGET =
      Pattern.compile("(?iu)\\b(?:bỏ (?:giới hạn )?|không giới hạn )(?:ngân sách|giá)\\b");
  private static final Pattern SHARED_UNIT =
      Pattern.compile(
          "(?iu)\\btừ (\\d+(?:[.,]\\d+)?) (đến (?:dưới )?\\d+(?:[.,]\\d+)?\\s*(triệu|củ|tr|k|nghìn|ngàn))\\b");
  private static final Pattern MODEL_CODE =
      Pattern.compile("(?iu)\\b[a-z]+-?[a-z]*\\d+[a-z0-9-]*\\b");
  private static final Pattern AMOUNT =
      Pattern.compile(
          "(?U)\\b(từ\\s+|đến\\s+(?:dưới\\s+)?|dưới\\s+|tối đa\\s+|không quá\\s+)?"
              + "(?:(\\d{1,3}(?:[.,\\p{Zs}]\\d{3})+|\\d+)\\s*(?:đồng|vnđ|vnd|đ\\b|₫)"
              + "|(?![248](?-i:K)\\b)(\\d+(?:[,.]\\d+)?)\\s*(triệu|củ|tr|k|nghìn|ngàn)\\b(\\s+rưỡi)?)",
          Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

  static ChatContext from(ChatRequest request, List<String> categories) {
    var turns = new ArrayList<String>();
    request.history().stream()
        .filter(m -> m.role().equals("user"))
        .forEach(m -> turns.addAll(List.of(m.content().split("\\n(?=Đang xem: )", 2))));
    turns.add(request.question());
    String category = null;
    String viewing = null;
    boolean cancelled = false;
    BigDecimal min = null, max = null;
    boolean strict = false;
    var terms = new ArrayList<String>();
    for (String turn : turns) {
      if (turn.startsWith("Đang xem: ")) {
        viewing = turn;
        continue;
      }
      // Shop questions say nothing about the product, so keep them out of the search.
      if (ChatRules.reply(turn, categories).isPresent()) continue;
      var clearBudget = CLEAR_BUDGET.matcher(turn);
      if (clearBudget.find()) {
        min = max = null;
        strict = false;
        turn = clearBudget.replaceAll("").strip();
      }
      var rejected = REJECTED_TOPIC.matcher(turn);
      if (rejected.find()) {
        String rejectedCategory = categoryOf(rejected.group(), categories);
        if (category == null || category.equalsIgnoreCase(rejectedCategory)) {
          terms.clear();
          category = null;
          min = max = null;
          strict = false;
          cancelled = true;
        }
        turn = rejected.replaceAll("").strip();
      }
      String next = categoryOf(turn, categories);
      if (next != null && !next.equalsIgnoreCase(category)) {
        if (category != null || replacesModel(terms, turn)) {
          terms.clear();
          min = max = null;
          strict = false;
        }
        category = next;
      }
      turn = SHARED_UNIT.matcher(turn).replaceAll("từ $1 $3 $2");
      var matcher = AMOUNT.matcher(turn);
      while (matcher.find()) {
        String prefix =
            matcher.group(1) == null ? "" : matcher.group(1).strip().toLowerCase(Locale.ROOT);
        BigDecimal value;
        if (matcher.group(2) != null) {
          value = new BigDecimal(matcher.group(2).replaceAll("[.,\\p{Zs}]", ""));
        } else {
          value = new BigDecimal(matcher.group(3).replace(',', '.'));
          if (matcher.group(5) != null) value = value.add(new BigDecimal("0.5"));
          value =
              value.movePointRight(
                  switch (matcher.group(4).toLowerCase(Locale.ROOT)) {
                    case "k", "nghìn", "ngàn" -> 3;
                    default -> 6;
                  });
        }
        if (prefix.equals("từ")) {
          min = value;
          strict = false;
          max = null;
        } else {
          if (!prefix.startsWith("đến") || max != null) min = null;
          max = value;
          strict = prefix.endsWith("dưới");
        }
      }
      String term = matcher.replaceAll(" ").strip();
      if (!term.isEmpty()) terms.add(term);
    }
    if (viewing != null && !cancelled) {
      String viewedCategory = categoryOf(viewing, categories);
      if (category == null) category = viewedCategory;
      if (viewedCategory == null || viewedCategory.equalsIgnoreCase(category)) terms.add(viewing);
      else if ("Màng lọc không khí".equalsIgnoreCase(category)) {
        MODEL_CODE.matcher(viewing).results().forEach(match -> terms.add(match.group()));
      }
    }
    String query = String.join(" ", terms);
    if (query.isBlank() && (min != null || max != null)) query = request.question();
    return new ChatContext(query, category, min, max, strict);
  }

  private static boolean replacesModel(List<String> terms, String turn) {
    var previous = MODEL_CODE.matcher(String.join(" ", terms));
    if (!previous.find()) return false;
    return MODEL_CODE
        .matcher(turn)
        .results()
        .noneMatch(m -> m.group().equalsIgnoreCase(previous.group()));
  }

  private static String categoryOf(String turn, List<String> categories) {
    String text = turn.toLowerCase(Locale.ROOT);
    int water = text.indexOf("máy lọc nước");
    String selected = water < 0 ? null : "Máy lọc nước";
    int first = water < 0 ? Integer.MAX_VALUE : water;
    int longest = selected == null ? 0 : selected.length();
    // Prefer the first product mentioned, then the most specific name at that position.
    for (String category : categories) {
      String name = category.toLowerCase(Locale.ROOT);
      var terms =
          switch (name) {
            case "màng lọc không khí" -> List.of(name, "màng lọc", "lõi lọc");
            case "máy lọc không khí" -> List.of(name, "máy lọc");
            default ->
                name.startsWith("cảm biến")
                    ? List.of(
                        name, "cảm biến", "nhiệt ẩm kế", "máy đo không khí", "đo bụi", "đo co2")
                    : List.of(name);
          };
      for (String term : terms) {
        int index = text.indexOf(term);
        if (term.isBlank() || index < 0) continue;
        if (index < first || (index == first && term.length() > longest)) {
          first = index;
          longest = term.length();
          selected = category;
        }
      }
    }
    return selected;
  }

  static ChatRequest modelRequest(ChatRequest request) {
    return modelRequest(request, false, List.of());
  }

  static ChatRequest modelRequest(
      ChatRequest request, boolean followUp, List<Long> shownProductIds) {
    // Database filtering already enforces the current budget, and the model echoes amounts it sees.
    // A follow-up drops old assistant prose so the model answers the new question instead of
    // parroting it.
    var history =
        request.history().stream()
            .filter(m -> !followUp || "user".equals(m.role()))
            .map(m -> new ChatRequest.Message(m.role(), withoutAmounts(m.content())))
            .filter(m -> !m.content().isEmpty())
            .toList();
    String question = withoutAmounts(request.question());
    var shown = shownProductIds == null ? List.<Long>of() : List.copyOf(shownProductIds);
    return new ChatRequest(question.isEmpty() ? request.question() : question, history, shown);
  }

  private static String withoutAmounts(String text) {
    return AMOUNT
        .matcher(SHARED_UNIT.matcher(text).replaceAll("từ $1 $3 $2"))
        .replaceAll(" ")
        .strip();
  }

  boolean hasBudget() {
    return minimum != null || maximum != null;
  }

  boolean matches(String actual, BigDecimal price) {
    return (category == null || category.equalsIgnoreCase(actual))
        && (minimum == null || price.compareTo(minimum) >= 0)
        && (maximum == null
            || (strict ? price.compareTo(maximum) < 0 : price.compareTo(maximum) <= 0));
  }
}
