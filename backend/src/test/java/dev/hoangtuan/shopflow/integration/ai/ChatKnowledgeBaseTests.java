package dev.hoangtuan.shopflow.integration.ai;

import static org.assertj.core.api.Assertions.assertThat;

import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class ChatKnowledgeBaseTests {
  // Mirrors NineRouterClient.MONEY so curated knowledge never echoes disallowed price strings.
  private static final Pattern MONEY =
      Pattern.compile(
          "(?U)(?<!đánh\\s)\\bgiá\\s*(?:là|khoảng|chỉ|:)?\\s*\\d+(?:[.,]\\d+)*(?:k\\b|\\b)"
              + "|(?<!\\d)\\d{1,3}(?:[.,\\p{Zs}]\\d{3})++(?!\\d|\\s*(?:m[²³]?|cm|mm|kg|g|w|kw|hz|pa|l|rpm|ion|mah|db|µm|um|giờ|phút|ngày|tháng|năm|lần)\\b)"
              + "|(?<!\\d)(?![248](?-i:K)\\b)\\d[\\d\\s.,]*+(?:₫|\\$|(?:đ|đồng|vnd|vnđ|usd|triệu|củ|tr|k|nghìn|ngàn|million|thousand)(?!\\p{L}))"
              + "|(?:\\$|₫|vnd|vnđ|usd)\\s*\\d",
          Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

  @Test
  void selectsRelevantSectionsForRoomSizeNoiseAndFilterCompatibility() throws Exception {
    var kb = new ChatKnowledgeBase(new ClassPathResource("chat-knowledge-base.md"));

    String room = kb.select(new ChatRequest("Phòng ngủ 35m² cần máy êm dưới 25 dB", List.of()));
    assertThat(room)
        .contains("Chọn máy theo diện tích phòng và CADR")
        .contains("Độ ồn thực tế và tiêu chí chọn máy cho phòng ngủ");

    String filter =
        kb.select(
            new ChatRequest(
                "Màng lọc thay thế cho Winix Zero S có dùng Filter A không?", List.of()));
    assertThat(filter).contains("Quy tắc tương thích màng lọc thay thế").contains("116130");

    String comparison =
        kb.select(
            new ChatRequest("So sánh ưu điểm và nhược điểm 2 máy này, lý do nên mua", List.of()));
    assertThat(comparison).contains("Khung lập luận tư vấn và so sánh sản phẩm");

    assertThat(kb.select(new ChatRequest("hello", List.of()))).isEmpty();
  }

  @Test
  void knowledgeBaseContainsNoPriceStringsThatCouldTripOutputGuard() throws Exception {
    String content =
        new ClassPathResource("chat-knowledge-base.md").getContentAsString(StandardCharsets.UTF_8);
    assertThat(MONEY.matcher(content).find()).isFalse();
  }
}
