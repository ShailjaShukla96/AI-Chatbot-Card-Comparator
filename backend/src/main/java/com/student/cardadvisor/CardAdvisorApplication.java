package com.student.cardadvisor;

import com.student.cardadvisor.ai.ProviderMode;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CardAdvisorApplication {

    public static void main(String[] args) {
        // Spring AI picks the chat model from spring.ai.model.chat. Set it from AI_PROVIDER_MODE
        // before startup so only the selected provider is enabled.
        ProviderMode mode = ProviderMode.fromConfig(System.getenv("AI_PROVIDER_MODE"));
        System.setProperty("spring.ai.model.chat", mode.springAiChatName());
        SpringApplication.run(CardAdvisorApplication.class, args);
    }
}
