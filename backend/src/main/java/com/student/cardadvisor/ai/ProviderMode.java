package com.student.cardadvisor.ai;

import java.util.Locale;

/** LLM provider selected by AI_PROVIDER_MODE. */
public enum ProviderMode {
    GOOGLE("google", "GOOGLE_AI_STUDIO_API_KEY"),
    ANTHROPIC("anthropic", "ANTHROPIC_API_KEY");

    private final String configValue;
    private final String requiredKeyName;

    ProviderMode(String configValue, String requiredKeyName) {
        this.configValue = configValue;
        this.requiredKeyName = requiredKeyName;
    }

    public String requiredKeyName() {
        return requiredKeyName;
    }

    /** Value of Spring AI's spring.ai.model.chat property that enables this provider's chat model. */
    public String springAiChatName() {
        return this == GOOGLE ? "google-genai" : "anthropic";
    }

    /** Parses AI_PROVIDER_MODE. Throws with a clear message when missing or unknown. */
    public static ProviderMode fromConfig(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalStateException("AI_PROVIDER_MODE is not set. Use 'google' or 'anthropic'.");
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        for (ProviderMode mode : values()) {
            if (mode.configValue.equals(normalized)) {
                return mode;
            }
        }
        throw new IllegalStateException("AI_PROVIDER_MODE must be 'google' or 'anthropic', but was '" + raw + "'.");
    }
}
