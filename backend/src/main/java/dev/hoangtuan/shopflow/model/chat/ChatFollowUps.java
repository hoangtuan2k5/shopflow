package dev.hoangtuan.shopflow.model.chat;

import java.text.Normalizer;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Detect follow-ups that refer to the product cards already shown to the customer. */
public final class ChatFollowUps {
  /** Card order is 1-based; {@code ordinal} is 0 when the customer did not name one card. */
  public record Focus(int ordinal, Long targetId) {}

  private static final String NUMBER = "[1-9]|mot|hai|ba|bon|nam|sau|bay|tam|chin";
  // "mấy" and "máy" both normalize to "may", so allow an optional noun before "số/thứ".
  private static final Pattern ORDINAL =
      Pattern.compile(
          "\\b(?:(?:mau|may|cai|chiec|san pham)\\s+)?(?:thu|so)\\s+(?:(?:thu|so)\\s+)?("
              + NUMBER
              + ")\\b");
  // "mẫu 3" / "máy 2", but not amounts such as "máy 3 triệu" or "2 máy còn lại".
  private static final Pattern SHORT_ORDINAL =
      Pattern.compile(
          "\\b(?:mau|may|cai|chiec|san pham)\\s+("
              + NUMBER
              + ")\\b(?!\\s*(?:\\d|trieu\\b|cu\\b|tr\\b|k\\b|nghin\\b|ngan\\b|dong\\b|vnd\\b))");
  private static final List<Pattern> ORDINALS = List.of(ORDINAL, SHORT_ORDINAL);
  private static final Pattern COMPARE =
      Pattern.compile(
          "\\b(?:dat hon|dang mua|dang tien|co gi hon|co gi dang|khac gi|khac nhau|khac biet|"
              + "so sanh|so voi|hon khong|tot hon|cao hon|re hon|chenh lech|nen mua|co nen|"
              + "uu diem|nhuoc diem)\\b");

  private ChatFollowUps() {}

  public static Optional<Focus> focus(String question, List<Long> shownProductIds) {
    if (question == null || shownProductIds == null || shownProductIds.isEmpty())
      return Optional.empty();
    var shown = shownProductIds.stream().filter(id -> id != null).distinct().toList();
    if (shown.isEmpty()) return Optional.empty();
    String text = normalize(question);
    var ordinals = new LinkedHashSet<Integer>();
    boolean mentionsOrdinal = false;
    for (Pattern pattern : ORDINALS) {
      var matcher = pattern.matcher(text);
      while (matcher.find()) {
        mentionsOrdinal = true;
        ordinals.add(ordinal(matcher.group(1)));
      }
    }
    boolean compare = COMPARE.matcher(text).find();
    if (!mentionsOrdinal && !compare) return Optional.empty();
    if (ordinals.size() == 1) {
      int ordinal = ordinals.iterator().next();
      if (ordinal <= shown.size()) return Optional.of(new Focus(ordinal, shown.get(ordinal - 1)));
    }
    return Optional.of(new Focus(0, null));
  }

  /** True when the question reads like a follow-up or comparison rather than a fresh search. */
  public static boolean isFollowUp(String question) {
    if (question == null) return false;
    String text = normalize(question);
    return ORDINALS.stream().anyMatch(pattern -> pattern.matcher(text).find())
        || COMPARE.matcher(text).find();
  }

  private static int ordinal(String value) {
    return switch (value) {
      case "mot" -> 1;
      case "hai" -> 2;
      case "ba" -> 3;
      case "bon" -> 4;
      case "nam" -> 5;
      case "sau" -> 6;
      case "bay" -> 7;
      case "tam" -> 8;
      case "chin" -> 9;
      default -> Integer.parseInt(value);
    };
  }

  private static String normalize(String text) {
    return Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
        .replaceAll("\\p{M}", "")
        .replace('đ', 'd')
        .replaceAll("[^a-z0-9]+", " ")
        .strip();
  }
}
