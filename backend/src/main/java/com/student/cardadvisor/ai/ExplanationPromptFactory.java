package com.student.cardadvisor.ai;

import com.student.cardadvisor.recommendation.model.RecommendationResult;
import com.student.cardadvisor.recommendation.model.RecommendationResult.CardSummary;
import com.student.cardadvisor.recommendation.model.UserPreference;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Fills prompts/recommendation-explainer.st with the profile and one card's breakdown only. */
@Component
public class ExplanationPromptFactory {

    private final String template;

    public ExplanationPromptFactory() {
        try {
            this.template = new ClassPathResource("prompts/recommendation-explainer.st")
                    .getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read prompts/recommendation-explainer.st", e);
        }
    }

    public String build(UserPreference pref, RecommendationResult result) {
        RecommendationResult.Breakdown b = result.breakdown();
        CardSummary card = result.card();
        return template
                .replace("{income}", String.valueOf(pref.income()))
                .replace("{monthlySpend}", String.valueOf(pref.monthlySpend()))
                .replace("{spendFocus}", pref.spendFocus().jsonValue())
                .replace("{feeLimit}", String.valueOf(pref.feeLimit()))
                .replace("{wantsLounge}", String.valueOf(pref.wantsLounge()))
                .replace("{preferredBenefit}", pref.preferredBenefit())
                .replace("{cardName}", card == null ? result.cardId() : card.displayName())
                .replace("{bank}", card == null ? "" : card.bank())
                .replace("{tier}", card == null ? "" : card.tier())
                .replace("{cardId}", result.cardId())
                .replace("{rank}", String.valueOf(result.rank()))
                .replace("{score}", String.valueOf(result.score()))
                .replace("{annualFee}", String.valueOf(b.annualFee()))
                .replace("{spendCategory}", String.valueOf(b.spendCategory()))
                .replace("{benefit}", String.valueOf(b.preferredBenefit()))
                .replace("{lounge}", String.valueOf(b.lounge()))
                .replace("{waiver}", String.valueOf(b.waiver()));
    }
}
