package dev.hoangtuan.shopflow.model.chat;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ChatFollowUpsTests {
  private static final List<Long> SHOWN = List.of(145L, 136L, 155L);

  @ParameterizedTest
  @CsvSource({
    "'mẫu thứ 3 có gì đáng mua?',3,155",
    "'số 2 đắt hơn không?',2,136",
    "'máy thứ ba hợp phòng nào?',3,155",
    "'mẫu 1 khác gì?',1,145",
    "'mẫu thứ 3 / số 3',3,155",
    "'sản phẩm thứ 2',2,136",
    "'mấy số 3 lại đắt hơn 2 máy còn lại ? nó có gì đáng mua so với 2 máy em đề xuất',3,155"
  })
  void resolvesTheSingleNamedCardInDisplayedOrder(String question, int ordinal, long targetId) {
    assertThat(ChatFollowUps.focus(question, SHOWN))
        .contains(new ChatFollowUps.Focus(ordinal, targetId));
    assertThat(ChatFollowUps.isFollowUp(question)).isTrue();
  }

  @ParameterizedTest
  @CsvSource({
    "'so sánh mẫu thứ 2 và mẫu thứ 3'",
    "'mẫu thứ 2 và mẫu thứ 5'",
    "'mẫu thứ ba hay mẫu thứ hai?'",
    "'mẫu thứ 5 có tốt không?'",
    "'vì sao nó đắt hơn 2 máy còn lại?'",
    "'nó có gì đáng mua so với 2 máy em đề xuất'"
  })
  void followUpWithoutOneValidTargetHasNoSingleTarget(String question) {
    assertThat(ChatFollowUps.focus(question, SHOWN)).contains(new ChatFollowUps.Focus(0, null));
    assertThat(ChatFollowUps.isFollowUp(question)).isTrue();
  }

  @ParameterizedTest
  @CsvSource({
    "'Máy lọc không khí dưới 3 triệu'",
    "'Máy lọc cho phòng ngủ'",
    "'máy 3 triệu'",
    "'mẫu 3 triệu'",
    "'2 máy còn lại'",
    "'Shop ở đâu?'"
  })
  void freshSearchQuestionsAreNotFollowUps(String question) {
    assertThat(ChatFollowUps.focus(question, SHOWN)).isEmpty();
    assertThat(ChatFollowUps.isFollowUp(question)).isFalse();
  }

  @Test
  void focusRequiresShownProductIdsAndDeduplicatesThem() {
    assertThat(ChatFollowUps.focus("mẫu thứ 3", List.of())).isEmpty();
    assertThat(ChatFollowUps.focus("mẫu thứ 3", null)).isEmpty();
    assertThat(ChatFollowUps.focus(null, SHOWN)).isEmpty();
    assertThat(ChatFollowUps.isFollowUp(null)).isFalse();
    assertThat(ChatFollowUps.focus("mẫu thứ 2", Arrays.asList(null, 145L, 145L, 155L)))
        .contains(new ChatFollowUps.Focus(2, 155L));
  }
}
