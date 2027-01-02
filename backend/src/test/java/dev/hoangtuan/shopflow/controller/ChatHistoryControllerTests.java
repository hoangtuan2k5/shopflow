package dev.hoangtuan.shopflow.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
class ChatHistoryControllerTests {
  @Autowired MockMvc mvc;

  @Test
  void requiresShopOwnerRole() throws Exception {
    mvc.perform(get("/chat-history")).andExpect(status().isUnauthorized());
    mvc.perform(get("/chat-history").with(user("customer").roles("CUSTOMER")))
        .andExpect(status().isForbidden());
    mvc.perform(get("/chat-history/export").with(user("warehouse").roles("WAREHOUSE")))
        .andExpect(status().isForbidden());
  }

  @Test
  void persistsRuleTurnAndSupportsOwnerSearchDetailAndExports() throws Exception {
    String conversationId = "test-conv-" + UUID.randomUUID();
    mvc.perform(
            post("/chat/messages")
                .with(csrf())
                .header("X-Chat-Conversation-Id", conversationId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"Mấy giờ mở cửa?\",\"history\":[]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.reply").isNotEmpty());

    mvc.perform(get("/chat-history").param("q", "mở cửa").with(user("owner").roles("SHOP_OWNER")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[?(@.id=='" + conversationId + "')]").isNotEmpty());

    mvc.perform(get("/chat-history/" + conversationId).with(user("owner").roles("SHOP_OWNER")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.messages.length()").value(2))
        .andExpect(jsonPath("$.messages[0].role").value("user"))
        .andExpect(jsonPath("$.messages[0].content").value("Mấy giờ mở cửa?"))
        .andExpect(jsonPath("$.messages[1].role").value("assistant"))
        .andExpect(jsonPath("$.messages[1].replySource").value("RULE"));

    byte[] md =
        mvc.perform(
                get("/chat-history/export")
                    .param("format", "md")
                    .param("conversationId", conversationId)
                    .with(user("owner").roles("SHOP_OWNER")))
            .andExpect(status().isOk())
            .andExpect(
                header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".md")))
            .andReturn()
            .getResponse()
            .getContentAsByteArray();
    assertThat(new String(md, StandardCharsets.UTF_8))
        .contains(conversationId)
        .contains("Mấy giờ mở cửa?");

    byte[] csv =
        mvc.perform(
                get("/chat-history/export")
                    .param("format", "csv")
                    .param("conversationId", conversationId)
                    .with(user("owner").roles("SHOP_OWNER")))
            .andExpect(status().isOk())
            .andExpect(
                header()
                    .string("Content-Disposition", org.hamcrest.Matchers.containsString(".csv")))
            .andReturn()
            .getResponse()
            .getContentAsByteArray();
    assertThat(new String(csv, StandardCharsets.UTF_8))
        .startsWith("\uFEFFconversation_id,")
        .contains("Mấy giờ mở cửa?");

    mvc.perform(
            get("/chat-history/export")
                .param("format", "json")
                .param("conversationId", conversationId)
                .with(user("owner").roles("SHOP_OWNER")))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$[0].id").value(conversationId));

    mvc.perform(
            get("/chat-history/export")
                .param("format", "xml")
                .with(user("owner").roles("SHOP_OWNER")))
        .andExpect(status().isBadRequest());
  }

  @Test
  void neutralizesCsvFormulaInjectionInExportedMessages() throws Exception {
    String conversationId = "csv-safe-" + UUID.randomUUID();
    mvc.perform(
            post("/chat/messages")
                .with(csrf())
                .header("X-Chat-Conversation-Id", conversationId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"=1+1 mở cửa\",\"history\":[]}"))
        .andExpect(status().isServiceUnavailable());

    byte[] csv =
        mvc.perform(
                get("/chat-history/export")
                    .param("format", "csv")
                    .param("conversationId", conversationId)
                    .with(user("owner").roles("SHOP_OWNER")))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsByteArray();
    assertThat(new String(csv, StandardCharsets.UTF_8)).contains("\"'=1+1 mở cửa\"");
  }
}
