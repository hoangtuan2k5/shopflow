package dev.hoangtuan.shopflow.service;

import static org.assertj.core.api.Assertions.assertThat;

import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ChatOpenersTests {
  private ChatContext context(String question) {
    return ChatContext.from(
        new ChatRequest(question, List.of()), List.of("Máy lọc không khí", "Màng lọc không khí"));
  }

  @ParameterizedTest
  @CsvSource({
    "So sánh Winix C535 và A231 dưới 5 triệu,so sánh",
    "Máy lọc không khí dưới 3 triệu,ngân sách",
    "Máy lọc cho phòng ngủ,máy lọc không khí",
    "Shop có bán tủ lạnh không?,xem giúp mình"
  })
  void matchesTheSituation(String question, String expected) {
    assertThat(ChatOpeners.options(question, context(question)))
        .anyMatch(opener -> opener.contains(expected));
  }

  @Test
  void followUpQuestionsUseCompareOpenersInsteadOfBudget() {
    var question = "Sao mấy số 3 lại đắt hơn 2 máy còn lại dưới 3 triệu?";
    assertThat(ChatOpeners.options(question, context(question)))
        .noneMatch(opener -> opener.contains("ngân sách"))
        .anyMatch(opener -> opener.contains("mẫu"));
  }

  @Test
  void followUpUsesCompareOpenerInsteadOfBudget() {
    var question = "Sao mấy số 3 lại đắt hơn 2 máy còn lại dưới 3 triệu?";
    assertThat(ChatOpeners.options(question, context(question)))
        .noneMatch(opener -> opener.contains("ngân sách"))
        .anyMatch(opener -> opener.contains("mẫu"));
  }

  @Test
  void avoidsUsedOpenersUntilAllAreUsed() {
    String question = "Tủ lạnh";
    var options = ChatOpeners.options(question, context(question));
    var history =
        options.stream()
            .map(o -> new ChatRequest.Message("assistant", o + " Mình cần thêm gì không ạ?"))
            .toList();
    var one = history.subList(1, history.size());
    assertThat(ChatOpeners.pick(new ChatRequest(question, one), context(question)))
        .isEqualTo(options.getFirst());
    assertThat(options)
        .contains(ChatOpeners.pick(new ChatRequest(question, history), context(question)));
  }
}
