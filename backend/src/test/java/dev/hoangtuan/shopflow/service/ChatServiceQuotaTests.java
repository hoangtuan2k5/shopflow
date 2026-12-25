package dev.hoangtuan.shopflow.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import dev.hoangtuan.shopflow.exception.chat.ChatUnavailableException;
import dev.hoangtuan.shopflow.integration.ai.NineRouterClient;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChatServiceQuotaTests {
  @Test
  void oneModelFailureDoesNotTriggerAnotherAttempt() {
    var search = mock(CatalogSearch.class);
    var catalog = mock(CatalogReader.class);
    var client = mock(NineRouterClient.class);
    when(search.search(anyString(), anyInt())).thenReturn(List.of());
    when(catalog.findActiveByIds(anyList(), any())).thenReturn(List.of());
    when(client.generate(anyString(), any(), anyList(), any(Duration.class), any()))
        .thenThrow(new ChatUnavailableException());
    var service = new ChatService(search, catalog, client, new ChatQuotaGuard(3), "model", 0.7);
    assertThatThrownBy(() -> service.send(new ChatRequest("filter", List.of()), text -> {}))
        .isInstanceOf(ChatUnavailableException.class);
    verify(client)
        .generate(
            eq("model"),
            any(),
            anyList(),
            argThat(t -> !t.isNegative() && t.compareTo(Duration.ofSeconds(45)) <= 0),
            any());
  }
}
