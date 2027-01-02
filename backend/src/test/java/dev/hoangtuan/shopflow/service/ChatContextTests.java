package dev.hoangtuan.shopflow.service;

import static org.assertj.core.api.Assertions.assertThat;

import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ChatContextTests {
  private final List<String> categories =
      List.of("Máy lọc không khí", "Màng lọc không khí", "Cảm biến độ ẩm");

  @ParameterizedTest
  @CsvSource({
    "Dưới 4.000.000 đồng,4000000,false",
    "Dưới 4 triệu,4000000,false",
    "Dưới 4 củ,4000000,false",
    "4tr,4000000,true",
    "500k,500000,true",
    "500K,500000,true",
    "500 nghìn,500000,true",
    "3 triệu rưỡi,3500000,true",
    "'3,5 triệu',3500000,true",
    "Tối đa 5 triệu,5000000,true",
    "Không quá 5 triệu,5000000,true"
  })
  void budget(String question, BigDecimal amount, boolean inclusive) {
    var context = ChatContext.from(new ChatRequest(question, List.of()), categories);
    assertThat(context.matches(null, amount)).isEqualTo(inclusive);
    assertThat(context.matches(null, amount.subtract(BigDecimal.ONE))).isTrue();
    assertThat(context.matches(null, amount.add(BigDecimal.ONE))).isFalse();
  }

  @ParameterizedTest
  @CsvSource({
    "Màng lọc cho máy lọc không khí Sharp,Màng lọc không khí",
    "Máy lọc không khí có lõi lọc HEPA,Máy lọc không khí",
    "Lõi lọc cho máy lọc không khí,Màng lọc không khí"
  })
  void distinguishesProductFromCompatibleAccessory(String question, String expected) {
    assertThat(ChatContext.from(new ChatRequest(question, List.of()), categories).category())
        .isEqualTo(expected);
  }

  @Test
  void abbreviatedSwitchResetsOldBudget() {
    var history = List.of(new ChatRequest.Message("user", "Máy lọc không khí dưới 4 triệu"));
    var switched = ChatContext.from(new ChatRequest("Cho tôi xem cảm biến", history), categories);
    assertThat(switched.category()).isEqualTo("Cảm biến độ ẩm");
    assertThat(switched.hasBudget()).isFalse();
    assertThat(switched.query()).doesNotContain("Máy lọc");

    var airMonitorCategories =
        List.of("Máy lọc không khí", "Màng lọc không khí", "Cảm biến không khí và độ ẩm");
    assertThat(
            ChatContext.from(
                    new ChatRequest("Máy đo CO2 và nhiệt ẩm kế", List.of()), airMonitorCategories)
                .category())
        .isEqualTo("Cảm biến không khí và độ ẩm");
  }

  @ParameterizedTest
  @CsvSource({
    "Máy lọc không khí dưới 4 triệu,'Không cần máy lọc nữa, cho tôi xem cảm biến'",
    "Sharp FP-J80 dưới 4 triệu,Cho tôi xem cảm biến"
  })
  void discardsRejectedOrModelOnlyTopic(String previous, String question) {
    var history = List.of(new ChatRequest.Message("user", previous));
    var context = ChatContext.from(new ChatRequest(question, history), categories);
    assertThat(context.category()).isEqualTo("Cảm biến độ ẩm");
    assertThat(context.hasBudget()).isFalse();
    assertThat(context.query()).doesNotContain("máy lọc", "FP-J80");
  }

  @Test
  void keepsBudgetWhenCategoryIsFirstClarified() {
    var history = List.of(new ChatRequest.Message("user", "Dưới 4 triệu"));
    var context = ChatContext.from(new ChatRequest("Máy lọc không khí", history), categories);
    assertThat(context.maximum()).isEqualByComparingTo("4000000");
  }

  @Test
  void waterFilterNeverMatchesAirPurifier() {
    var context =
        ChatContext.from(new ChatRequest("Máy lọc nước dưới 5 triệu", List.of()), categories);
    assertThat(context.matches("Máy lọc không khí", BigDecimal.ONE)).isFalse();
    assertThat(context.matches("Máy lọc nước", BigDecimal.ONE)).isTrue();
  }

  @Test
  void rangeWithExclusiveCeilingKeepsItsFloor() {
    var context =
        ChatContext.from(
            new ChatRequest("Máy lọc không khí từ 3 triệu đến dưới 4 triệu", List.of()),
            categories);
    assertThat(context.query()).isEqualTo("Máy lọc không khí");
    assertThat(context.minimum()).isEqualByComparingTo("3000000");
    assertThat(context.maximum()).isEqualByComparingTo("4000000");
    assertThat(context.strict()).isTrue();
  }

  private ChatContext conversation(String question, String... previous) {
    var history =
        java.util.Arrays.stream(previous)
            .map(text -> new ChatRequest.Message("user", text))
            .toList();
    return ChatContext.from(new ChatRequest(question, history), categories);
  }

  @Test
  void viewingIsSecondaryToExplicitNeeds() {
    var viewing = "Đang xem: Máy lọc không khí Sharp FP-J80";
    var context = conversation("Có loại khác không?", "Màng lọc dưới 500k", viewing);
    assertThat(context.category()).isEqualTo("Màng lọc không khí");
    assertThat(context.maximum()).isEqualByComparingTo("500000");
    assertThat(context.query()).contains("FP-J80");
    assertThat(conversation("Máy này dùng cho phòng nào?", viewing).category())
        .isEqualTo("Máy lọc không khí");
  }

  @Test
  void clarifyingSameModelPreservesBudget() {
    var context = conversation("Máy lọc không khí Sharp FP-J80", "Sharp FP-J80 dưới 4 triệu");
    assertThat(context.maximum()).isEqualByComparingTo("4000000");
    assertThat(context.strict()).isTrue();
  }

  @Test
  void shopQuestionsDoNotAffectTheSearch() {
    var context = conversation("Dưới 4 triệu", "Máy lọc không khí", "Shop ở đâu?", "Cảm ơn");
    assertThat(context.query()).isEqualTo("Máy lọc không khí");
  }

  @Test
  void cancelTopicOrOnlyBudget() {
    var previous = "Máy lọc dưới 4 triệu";
    var cancelled = conversation("Không cần máy lọc nữa", previous);
    assertThat(cancelled.category()).isNull();
    assertThat(cancelled.hasBudget()).isFalse();
    assertThat(cancelled.query()).isEmpty();
    var unlimited = conversation("Bỏ giới hạn ngân sách", previous);
    assertThat(unlimited.category()).isEqualTo("Máy lọc không khí");
    assertThat(unlimited.hasBudget()).isFalse();
    assertThat(unlimited.query()).isEqualTo("Máy lọc");
  }

  @Test
  void sharedUnitAndSplitRangeKeepBothBounds() {
    var shared = conversation("Từ 3 đến 6 triệu", "Máy lọc không khí");
    assertThat(shared.minimum()).isEqualByComparingTo("3000000");
    assertThat(shared.maximum()).isEqualByComparingTo("6000000");
    assertThat(shared.query()).isEqualTo("Máy lọc không khí");
    var split = conversation("Đến dưới 4 triệu", "Máy lọc không khí từ 3 triệu");
    assertThat(split.minimum()).isEqualByComparingTo("3000000");
    assertThat(split.maximum()).isEqualByComparingTo("4000000");
    assertThat(split.strict()).isTrue();
  }

  @Test
  void resolutionIsNotABudget() {
    var request = new ChatRequest("Máy lọc không khí 4K", List.of());
    var context = ChatContext.from(request, categories);
    assertThat(context.hasBudget()).isFalse();
    assertThat(context.query()).isEqualTo(request.question());
  }

  @Test
  void productContextDoesNotOverwriteEarlierBudget() {
    var history =
        List.of(
            new ChatRequest.Message("user", "Máy lọc không khí dưới 4 triệu"),
            new ChatRequest.Message("user", "Phòng ngủ\nĐang xem: Máy lọc không khí A 500k"));
    var context = ChatContext.from(new ChatRequest("Phòng 20m²", history), categories);
    assertThat(context.query()).contains("Máy lọc không khí A", "Phòng ngủ", "20m²");
    assertThat(context.maximum()).isEqualByComparingTo("4000000");
  }

  @Test
  void latestBudgetReplacesRangeAndDoesNotFollowCategorySwitch() {
    var history =
        List.of(
            new ChatRequest.Message(
                "user", "Máy lọc không khí cho phòng ngủ từ 3 triệu đến 6 triệu"),
            new ChatRequest.Message("user", "Dưới 4 củ"),
            new ChatRequest.Message("assistant", "5 triệu"));
    var context = ChatContext.from(new ChatRequest("Phòng 20m²", history), categories);
    assertThat(context.query())
        .contains("Máy lọc không khí", "phòng ngủ", "20m²")
        .doesNotContain("triệu");
    assertThat(context.matches(categories.getFirst(), new BigDecimal("2000000"))).isTrue();
    assertThat(context.matches(categories.getFirst(), new BigDecimal("4000000"))).isFalse();
    assertThat(context.matches(categories.getLast(), BigDecimal.ONE)).isFalse();
    var prompt = ChatContext.modelRequest(new ChatRequest("Dưới 4 củ", history.subList(0, 1)));
    assertThat(prompt.question()).isEqualTo("Dưới 4 củ");
    assertThat(
            ChatContext.modelRequest(new ChatRequest("Máy lọc dưới 3 triệu", List.of())).question())
        .isEqualTo("Máy lọc");
    assertThat(prompt.history().getFirst().content()).isEqualTo("Máy lọc không khí cho phòng ngủ");
    var switched = ChatContext.from(new ChatRequest("Cảm biến độ ẩm", history), categories);
    assertThat(switched.hasBudget()).isFalse();
    assertThat(switched.query()).isEqualTo("Cảm biến độ ẩm");
  }

  @Test
  void followUpDropsAssistantHistoryAndKeepsShownIds() {
    var history =
        List.of(
            new ChatRequest.Message("user", "Máy lọc không khí dưới 3 triệu"),
            new ChatRequest.Message("assistant", "Mẫu thứ 3 là Levoit Core 300 giá 2.390.000"));
    var request = new ChatRequest("sao mẫu thứ 3 đắt hơn?", history, List.of(145L, 136L, 155L));

    var regular = ChatContext.modelRequest(request);
    assertThat(regular.history()).hasSize(2);
    assertThat(regular.shownProductIds()).isEmpty();

    var followUp = ChatContext.modelRequest(request, true, List.of(145L, 136L, 155L));
    assertThat(followUp.history()).hasSize(1);
    assertThat(followUp.history().getFirst().role()).isEqualTo("user");
    assertThat(followUp.history().getFirst().content()).doesNotContain("3 triệu");
    assertThat(followUp.question()).isEqualTo("sao mẫu thứ 3 đắt hơn?");
    assertThat(followUp.shownProductIds()).containsExactly(145L, 136L, 155L);

    assertThat(ChatContext.modelRequest(request, true, null).shownProductIds()).isEmpty();
  }
}
