package com.student.cardadvisor;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** The one API happy path: login, then recommend with the playbook sample profile. */
@SpringBootTest(properties = {
        "ai.provider-mode=google",
        "ai.chat-model=test-model",
        "ai.google-ai-studio-api-key=test-key",
        "demo.username=demo",
        "demo.password=test-pass"
})
@AutoConfigureMockMvc
class ApiHappyPathTest {

    private static final String SAMPLE_PROFILE = """
            {"income":70000,"monthlySpend":25000,"spendFocus":"travel",
             "feeLimit":1000,"wantsLounge":true,"preferredBenefit":"cashback"}
            """;

    @Autowired
    private MockMvc mvc;

    /** Stands in for the live LLM so the test needs no network or key. */
    @MockitoBean
    private ChatModel chatModel;

    @Test
    void loginThenRecommend_returnsRankedCardsWithExplanations() throws Exception {
        when(chatModel.call(anyString())).thenReturn("A strong fit for frequent travel spend.");

        String loginBody = mvc.perform(post("/api/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"demo\",\"password\":\"test-pass\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(loginBody, "$.token");

        mvc.perform(post("/api/recommend")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SAMPLE_PROFILE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(3))
                .andExpect(jsonPath("$.results[0].cardId").value("CARD-005"))
                .andExpect(jsonPath("$.results[0].score").value(94))
                .andExpect(jsonPath("$.results[0].explanationStatus").value("OK"))
                .andExpect(jsonPath("$.results[0].explanation").isNotEmpty());
    }
}
