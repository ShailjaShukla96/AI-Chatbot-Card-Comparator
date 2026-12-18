package com.student.cardadvisor.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.student.cardadvisor.cards.model.SpendCategory;
import com.student.cardadvisor.recommendation.model.RecommendationResult;
import com.student.cardadvisor.recommendation.model.RecommendationResult.Breakdown;
import com.student.cardadvisor.recommendation.model.RecommendationResult.CardSummary;
import com.student.cardadvisor.recommendation.model.UserPreference;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;

/** Explanation-only check: the LLM adds text and never changes score or rank. */
class ExplanationServiceTest {

    private final UserPreference pref =
            new UserPreference(70000, 25000, SpendCategory.TRAVEL, 1000, true, "cashback");

    private static CardSummary card(String name) {
        return new CardSummary(name, "Harbor Credit", "Premium", 450, 4, 4, 2, List.of("cashback"));
    }

    private final List<RecommendationResult> ranked = List.of(
            new RecommendationResult("CARD-005", 1, 94, "ELIGIBLE", new Breakdown(20, 24, 25, 15, 10),
                    List.of("Annual fee of ₹450 is within your ₹1,000 limit."), null, null, card("Harbor Journey")),
            new RecommendationResult("CARD-001", 2, 72, "ELIGIBLE", new Breakdown(20, 27, 0, 15, 10),
                    List.of("Spend fit for travel is strong."), null, null, card("Alder Voyager")),
            new RecommendationResult("CARD-006", 3, 67, "ELIGIBLE", new Breakdown(20, 12, 25, 0, 10),
                    List.of("Includes your preferred benefit: cashback."), null, null, card("Harbor Dine")));

    @Test
    void explanationIsAddedAndRankingIsUnchanged() {
        ChatModel model = mock(ChatModel.class);
        when(model.call(anyString())).thenReturn("A solid fit for frequent travel spend.");
        ExplanationService service = new ExplanationService(model, new ExplanationPromptFactory());

        List<RecommendationResult> out = service.explain(pref, ranked);

        assertThat(out).hasSameSizeAs(ranked);
        for (int i = 0; i < ranked.size(); i++) {
            RecommendationResult in = ranked.get(i);
            RecommendationResult res = out.get(i);
            assertThat(res.cardId()).isEqualTo(in.cardId());
            assertThat(res.rank()).isEqualTo(in.rank());
            assertThat(res.score()).isEqualTo(in.score());
            assertThat(res.breakdown()).isEqualTo(in.breakdown());
            assertThat(res.explanation()).contains("A solid fit").contains(ExplanationService.SAFETY_LINE);
            assertThat(res.explanationStatus()).isEqualTo("OK");
            assertThat(res.card()).isEqualTo(in.card());
        }
    }

    @Test
    void llmFailureUsesNonBlankFallbackAndKeepsRanking() {
        ChatModel model = mock(ChatModel.class);
        when(model.call(anyString())).thenThrow(new RuntimeException("provider unreachable"));
        ExplanationService service = new ExplanationService(model, new ExplanationPromptFactory());

        List<RecommendationResult> out = service.explain(pref, ranked);

        assertThat(out).extracting(RecommendationResult::rank).containsExactly(1, 2, 3);
        assertThat(out).extracting(RecommendationResult::score).containsExactly(94, 72, 67);
        assertThat(out).allMatch(r -> r.explanation() != null && !r.explanation().isBlank()
                && "FALLBACK".equals(r.explanationStatus())
                && r.explanation().contains(ExplanationService.SAFETY_LINE));
        assertThat(out.get(0).explanation()).contains("Ranked #1 with 94 of 100 points.");
    }
}
