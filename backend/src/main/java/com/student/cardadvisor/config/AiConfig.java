package com.student.cardadvisor.config;

import com.student.cardadvisor.ai.ProviderMode;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Fails startup with a clear message when the selected LLM provider is
 * misconfigured. Provider wiring itself is added with the explanation service.
 */
@Configuration
public class AiConfig implements InitializingBean {

    private final String providerMode;
    private final String chatModel;
    private final String googleApiKey;
    private final String anthropicApiKey;

    public AiConfig(
            @Value("${ai.provider-mode:}") String providerMode,
            @Value("${ai.chat-model:}") String chatModel,
            @Value("${ai.google-ai-studio-api-key:}") String googleApiKey,
            @Value("${ai.anthropic-api-key:}") String anthropicApiKey) {
        this.providerMode = providerMode;
        this.chatModel = chatModel;
        this.googleApiKey = googleApiKey;
        this.anthropicApiKey = anthropicApiKey;
    }

    @Override
    public void afterPropertiesSet() {
        ProviderMode mode = ProviderMode.fromConfig(providerMode);
        if (chatModel == null || chatModel.isBlank()) {
            throw new IllegalStateException("CHAT_MODEL is not set.");
        }
        String key = mode == ProviderMode.GOOGLE ? googleApiKey : anthropicApiKey;
        if (key == null || key.isBlank()) {
            throw new IllegalStateException(
                    mode.requiredKeyName() + " is not set, but AI_PROVIDER_MODE=" + providerMode.trim().toLowerCase()
                            + " requires it.");
        }
    }
}
