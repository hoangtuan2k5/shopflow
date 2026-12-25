package dev.hoangtuan.shopflow.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ChatRulesTests {
  private final List<String> categories = List.of("Máy lọc không khí", "Nồi cơm điện", "Áo");

  @ParameterizedTest
  @CsvSource({
    "Xin chào!,em chào mình",
    "Chào shop ạ,em chào mình",
    "'Ok, cảm ơn em nhé',em cảm ơn mình",
    "Shop ở đâu?,Phú Cát",
    "dia chi shop o dau,Phú Cát",
    "Cửa hàng mình ở chỗ nào,Phú Cát",
    "Mấy giờ mở cửa?,8:00",
    "Shop đóng cửa lúc mấy giờ,21:00",
    "'Chào shop, phí ship bao nhiêu?',chưa thu phí",
    "Giao hàng mất tiền không,chưa thu phí",
    "Đổi trả thế nào?,7 ngày",
    "Bảo hành bao lâu,tùy từng sản phẩm",
    "Winix C535 bảo hành thế nào?,tùy từng sản phẩm",
    "Nồi cơm điện có ship không?,chưa thu phí",
    "Có trả tiền mặt được không,bằng thẻ"
  })
  void answersCommonShopQuestions(String question, String expected) {
    assertThat(ChatRules.reply(question, categories).orElseThrow()).contains(expected);
  }

  @Test
  void categoryNameInsideAnotherWordIsNotAProduct() {
    assertThat(ChatRules.reply("Mình cần hỏi bảo hành", categories)).isPresent();
  }

  @Test
  void answersEveryTopicInOneQuestion() {
    assertThat(ChatRules.reply("Bảo hành bao lâu và phí ship thế nào?", categories).orElseThrow())
        .contains("bảo hành", "phí giao hàng");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "Chào shop, tư vấn máy lọc cho phòng ngủ",
        "Cần mua áo, có ship không?",
        "Lõi lọc nào có thể đổi trả?",
        "Máy lọc không khí dưới 3 triệu",
        "Loại nào mở cửa trên?",
        "Đang nhập địa chỉ thì bị lỗi",
        "Phòng 20m²"
      })
  void leavesProductAndUnknownQuestionsToTheModel(String question) {
    assertThat(ChatRules.reply(question, categories)).isEmpty();
  }
}
