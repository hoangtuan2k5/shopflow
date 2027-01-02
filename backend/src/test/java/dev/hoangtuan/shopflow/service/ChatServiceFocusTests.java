package dev.hoangtuan.shopflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import dev.hoangtuan.shopflow.dto.catalog.ProductDto;
import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import dev.hoangtuan.shopflow.integration.ai.NineRouterClient;
import dev.hoangtuan.shopflow.model.chat.Candidate;
import dev.hoangtuan.shopflow.model.chat.ModelReply;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ChatServiceFocusTests {
  private static final List<Long> SHOWN = List.of(145L, 136L, 155L);
  private final CatalogSearch search = mock(CatalogSearch.class);
  private final CatalogReader catalog = mock(CatalogReader.class);
  private final NineRouterClient router = mock(NineRouterClient.class);
  private final List<ProductDto.Detail> cards =
      List.of(
          detail(145L, "Xiaomi 4 Compact", "1890000"),
          detail(136L, "Sharp FP-J30E-A", "2090000"),
          detail(155L, "Levoit Core 300", "2390000"));
  private ChatService service;

  private static ProductDto.Detail detail(long id, String name, String price) {
    return new ProductDto.Detail(
        id, name, "Mô tả " + name, new BigDecimal(price), ProductDto.StockStatus.IN_STOCK, null);
  }

  @BeforeEach
  void setUp() {
    when(catalog.activeCategories()).thenReturn(List.of("Máy lọc không khí"));
    when(catalog.findActiveByIds(anyList(), any()))
        .thenAnswer(
            invocation -> {
              List<Long> ids = invocation.getArgument(0);
              return cards.stream()
                  .filter(card -> ids.contains(card.id()))
                  .sorted(java.util.Comparator.comparingInt(card -> ids.indexOf(card.id())))
                  .toList();
            });
    when(router.generate(anyString(), any(), anyList(), any(Duration.class), any()))
        .thenReturn(new ModelReply("Levoit Core 300 đáng cân nhắc.", List.of(155L)));
    service = new ChatService(search, catalog, router, new ChatQuotaGuard(10), "model", 0.7);
  }

  @Test
  void ordinalFollowUpUsesShownCardsSkipsSearchAndReturnsOnlyTargetCard() {
    when(router.generate(anyString(), any(), anyList(), any(Duration.class), any()))
        .thenReturn(
            new ModelReply(
                "Máy lọc không khí Levoit Core 300 đáng mua hơn nhờ màng H13 và bảo hành dài.",
                List.of(136L, 133L, 155L)));
    var request =
        new ChatRequest(
            "sao mấy số 3 lại đắt hơn 2 máy còn lại ? nó có gì đáng mua so với 2 máy em đề xuất",
            List.of(
                new ChatRequest.Message(
                    "user", "Tư vấn máy lọc không khí cho phòng khách dưới 3 triệu"),
                new ChatRequest.Message("assistant", "Dạ, em gợi ý ba mẫu phù hợp.")),
            SHOWN);

    var response = service.send(request, text -> {});

    verifyNoInteractions(search);
    assertThat(response.products()).extracting(ProductDto.ListItem::id).containsExactly(155L);
    assertThat(response.reply())
        .endsWith("Máy lọc không khí Levoit Core 300 đáng mua hơn nhờ màng H13 và bảo hành dài.");
    ArgumentCaptor<ChatRequest> sent = ArgumentCaptor.forClass(ChatRequest.class);
    var expectedCandidates =
        List.of(
            new Candidate(145, "Xiaomi 4 Compact", "Mô tả Xiaomi 4 Compact", "IN_STOCK", 1),
            new Candidate(136, "Sharp FP-J30E-A", "Mô tả Sharp FP-J30E-A", "IN_STOCK", 2),
            new Candidate(155, "Levoit Core 300", "Mô tả Levoit Core 300", "IN_STOCK", 3));
    verify(router)
        .generate(
            eq("model"),
            sent.capture(),
            argThat(candidates -> candidates.equals(expectedCandidates)),
            any(Duration.class),
            any());
    assertThat(sent.getValue().shownProductIds()).containsExactly(145L, 136L, 155L);
    assertThat(sent.getValue().history())
        .extracting(ChatRequest.Message::role)
        .containsExactly("user");
  }

  @Test
  void comparisonWithoutOrdinalKeepsAllowedIdsInModelOrder() {
    when(router.generate(anyString(), any(), anyList(), any(Duration.class), any()))
        .thenReturn(
            new ModelReply(
                "Mẫu Levoit Core 300 đắt hơn nhờ màng H13.",
                List.of(155L, 145L, 155L, 136L, 999L)));
    var request = new ChatRequest("vì sao nó đắt hơn 2 máy còn lại?", List.of(), SHOWN);

    var response = service.send(request, text -> {});

    verifyNoInteractions(search);
    assertThat(response.products())
        .extracting(ProductDto.ListItem::id)
        .containsExactly(155L, 145L, 136L);
    ArgumentCaptor<ChatRequest> sent = ArgumentCaptor.forClass(ChatRequest.class);
    verify(router).generate(eq("model"), sent.capture(), anyList(), any(Duration.class), any());
    assertThat(sent.getValue().shownProductIds()).containsExactly(145L, 136L, 155L);
  }

  @Test
  void ordinalFocusKeepsEmptyProductsForClarification() {
    when(router.generate(anyString(), any(), anyList(), any(Duration.class), any()))
        .thenReturn(new ModelReply("Mình đang hỏi mẫu thứ mấy trong 3 mẫu vừa xem ạ?", List.of()));
    var request = new ChatRequest("mẫu thứ 3 đắt hơn không?", List.of(), SHOWN);

    var response = service.send(request, text -> {});

    verifyNoInteractions(search);
    assertThat(response.products()).isEmpty();
    assertThat(response.reply()).endsWith("Mình đang hỏi mẫu thứ mấy trong 3 mẫu vừa xem ạ?");
  }

  @Test
  void fallsBackToSearchWhenShownCardsCannotAllBeLoaded() {
    when(catalog.findActiveByIds(eq(SHOWN), any())).thenReturn(List.of(cards.get(2)));
    when(search.search(anyString(), eq(5))).thenReturn(List.of(new CatalogSearch.Match(155L, 0.9)));
    var request = new ChatRequest("sao mẫu thứ 3 đắt hơn?", List.of(), SHOWN);

    var response = service.send(request, text -> {});

    verify(search).search(anyString(), eq(5));
    assertThat(response.products()).extracting(ProductDto.ListItem::id).containsExactly(155L);
    ArgumentCaptor<ChatRequest> sent = ArgumentCaptor.forClass(ChatRequest.class);
    verify(router).generate(eq("model"), sent.capture(), anyList(), any(Duration.class), any());
    assertThat(sent.getValue().shownProductIds()).isEmpty();
  }

  @Test
  void shownCardsWithoutFollowUpQuestionStillUseSearch() {
    when(search.search(anyString(), eq(5))).thenReturn(List.of(new CatalogSearch.Match(145L, 0.9)));
    when(router.generate(anyString(), any(), anyList(), any(Duration.class), any()))
        .thenReturn(new ModelReply("Xiaomi 4 Compact phù hợp.", List.of(145L)));
    var request = new ChatRequest("Máy lọc không khí cho phòng ngủ", List.of(), SHOWN);

    var response = service.send(request, text -> {});

    verify(search).search(anyString(), eq(5));
    assertThat(response.products()).extracting(ProductDto.ListItem::id).containsExactly(145L);
    ArgumentCaptor<ChatRequest> sent = ArgumentCaptor.forClass(ChatRequest.class);
    verify(router).generate(eq("model"), sent.capture(), anyList(), any(Duration.class), any());
    assertThat(sent.getValue().shownProductIds()).isEmpty();
  }
}
