package dev.hoangtuan.shopflow.service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Answer common shop questions from fixed patterns, without calling the model. */
final class ChatRules {
  private record Rule(Pattern pattern, String reply) {
    Rule(String pattern, String reply) {
      this(Pattern.compile(pattern), reply);
    }
  }

  // Patterns run on lowercase text without accents or punctuation.
  private static final List<Rule> SMALL_TALK =
      List.of(
          new Rule(
              "(da )?((xin )?chao|hello|hi|hey|alo|shop oi)( (shop|ban|em|ad|anh|chi|buoi (sang|trua|chieu|toi)|a|nhe|nha))*",
              "Dạ, em chào mình ạ. Em có thể giúp mình chọn sản phẩm, hoặc trả lời về địa chỉ, giờ mở"
                  + " cửa, giao hàng, đổi trả và bảo hành."),
          new Rule(
              "((ok|oke|da|vang) )*(cam on|thanks|thank you|tks|tam biet|bye)( (shop|ban|em|ad|anh|chi|nhieu|a|nhe|nha))*",
              "Dạ, em cảm ơn mình ạ. Khi nào cần thêm thông tin, mình cứ nhắn em nhé."));

  private static final List<Rule> SHOP_INFO =
      List.of(
          new Rule(
              "\\b(dia chi (cua )?(shop|cua hang)|(xin|cho) dia chi|(shop|cua hang)( minh| em)?( nam)? (o )?(dau|cho nao))\\b|^dia chi( o dau)?$",
              "Dạ, shop của anh Tuấn ở Phú Cát, Quốc Oai, Hà Nội ạ."),
          new Rule(
              "\\b(may gio (mo|dong)|gio (mo|dong) cua|gio lam viec|(mo|dong) cua (luc|may|den|tu|khong|chua))\\b",
              "Dạ, shop mở cửa từ 8:00 đến 21:00 hằng ngày ạ."),
          new Rule(
              "\\b(ship|giao hang|van chuyen)\\b",
              "Dạ, hiện shop chưa thu phí giao hàng ạ. Em chưa có thông tin chính xác về thời gian giao."),
          new Rule(
              "\\b(doi tra|tra hang|doi hang|hoan tien)\\b",
              "Dạ, shop nhận yêu cầu đổi trả trong 7 ngày kể từ khi nhận hàng. Mình liên hệ shop để được"
                  + " xem xét và duyệt yêu cầu ạ."),
          new Rule(
              "\\bbao hanh\\b",
              "Dạ, thời hạn bảo hành tùy từng sản phẩm ạ. Mình xem phần mô tả sản phẩm hoặc hỏi shop để"
                  + " được xác nhận nhé."),
          new Rule(
              "\\b(thanh toan|tra tien|tra gop|chuyen khoan|tien mat|quet the|cod)\\b",
              "Dạ, web hiện chỉ hỗ trợ thanh toán bằng thẻ ạ. Đây là bản demo nên giao dịch chỉ là mô"
                  + " phỏng."));

  private static final Pattern PRODUCT =
      Pattern.compile("\\b(?:(?:may|mang|loi|tam) loc|cam bien|[a-z]+\\d{2,}[a-z0-9]*|\\d{4,})\\b");
  private static final Pattern ADVICE =
      Pattern.compile(
          "\\b(?:tu van|goi y|tim|mua|chon|can|so sanh|duoi|re nhat|tot nhat|(?:loai|mau|may|cai|loc) nao)\\b");

  private ChatRules() {}

  /**
   * Return the fixed reply for a common shop question.
   *
   * <p><b>Non-obvious behavior:</b> returns empty when the question also asks for product advice,
   * so the model can answer it.
   */
  static Optional<String> reply(String question, List<String> categories) {
    String text = normalize(question);
    for (Rule rule : SMALL_TALK)
      if (rule.pattern().matcher(text).matches()) return Optional.of(rule.reply());
    if (ADVICE.matcher(text).find() && namesProduct(text, categories)) return Optional.empty();
    String replies =
        SHOP_INFO.stream()
            .filter(rule -> rule.pattern().matcher(text).find())
            .map(Rule::reply)
            .collect(Collectors.joining("\n"));
    return replies.isEmpty() ? Optional.empty() : Optional.of(replies);
  }

  private static boolean namesProduct(String text, List<String> categories) {
    // Compare whole words: "ao" is also part of "bao hanh".
    return PRODUCT.matcher(text).find()
        || categories.stream()
            .anyMatch(name -> (" " + text + " ").contains(" " + normalize(name) + " "));
  }

  static String normalize(String text) {
    return Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
        .replaceAll("\\p{M}", "")
        .replace('đ', 'd')
        .replaceAll("[^a-z0-9]+", " ")
        .strip();
  }
}
