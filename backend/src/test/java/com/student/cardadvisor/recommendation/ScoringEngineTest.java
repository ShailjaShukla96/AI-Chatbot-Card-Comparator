package com.student.cardadvisor.recommendation;

import static org.assertj.core.api.Assertions.assertThat;

import com.student.cardadvisor.cards.model.CardProfile;
import com.student.cardadvisor.cards.model.SpendCategory;
import com.student.cardadvisor.recommendation.model.RecommendationResult;
import com.student.cardadvisor.recommendation.model.UserPreference;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class ScoringEngineTest {

    private final ScoringEngine engine = new ScoringEngine();

    /** Loads the real demo catalog so tests check the shipped data. */
    private List<CardProfile> demoCards() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/cards.json")) {
            return List.of(JsonMapper.builder().build().readValue(in, CardProfile[].class));
        }
    }

    private static UserPreference profile(int income, int monthlySpend, SpendCategory focus,
                                          int feeLimit, boolean lounge, String benefit) {
        return new UserPreference(income, monthlySpend, focus, feeLimit, lounge, benefit);
    }

    private static Map<SpendCategory, Double> weights(double all) {
        Map<SpendCategory, Double> w = new EnumMap<>(SpendCategory.class);
        for (SpendCategory c : SpendCategory.values()) {
            w.put(c, all);
        }
        return w;
    }

    @Test
    void demoScenario_returnsExpectedTop3WithBreakdown() throws Exception {
        // Playbook sample: income 70000, travel, fee limit 1000, lounge yes, cashback, monthly spend 25000.
        UserPreference demo = profile(70000, 25000, SpendCategory.TRAVEL, 1000, true, "cashback");

        List<RecommendationResult> ranked = engine.rankEligible(demo, demoCards());
        List<RecommendationResult> top3 = ranked.subList(0, 3);

        assertThat(top3).extracting(RecommendationResult::cardId)
                .containsExactly("CARD-005", "CARD-001", "CARD-006");
        assertThat(top3).extracting(RecommendationResult::score).containsExactly(94, 72, 67);
        assertThat(top3).extracting(RecommendationResult::rank).containsExactly(1, 2, 3);

        RecommendationResult.Breakdown b = top3.get(0).breakdown();
        assertThat(b.annualFee()).isEqualTo(20);
        assertThat(b.spendCategory()).isEqualTo(24);
        assertThat(b.preferredBenefit()).isEqualTo(25);
        assertThat(b.lounge()).isEqualTo(15);
        assertThat(b.waiver()).isEqualTo(10);
    }

    @Test
    void ineligibleCards_neverAppearInRankedOutput() throws Exception {
        // Income 30000: only CARD-002 (30000), CARD-004 (25000), CARD-008 (20000) meet minIncome.
        UserPreference low = profile(30000, 25000, SpendCategory.TRAVEL, 1000, true, "cashback");

        List<RecommendationResult> ranked = engine.rankEligible(low, demoCards());

        assertThat(ranked).extracting(RecommendationResult::cardId)
                .containsExactlyInAnyOrder("CARD-002", "CARD-004", "CARD-008");
        assertThat(ranked).allMatch(r -> r.eligibility().equals("ELIGIBLE"));
    }

    @Test
    void noEligibleCards_returnsEmptyList() throws Exception {
        UserPreference tooLow = profile(10000, 25000, SpendCategory.TRAVEL, 1000, true, "cashback");

        assertThat(engine.rankEligible(tooLow, demoCards())).isEmpty();
    }

    @Test
    void lowMonthlySpend_givesNoWaiverPoints() throws Exception {
        // 1000 * 12 = 12000, below every waiver threshold in the catalog.
        UserPreference lowSpend = profile(70000, 1000, SpendCategory.TRAVEL, 1000, true, "cashback");

        List<RecommendationResult> ranked = engine.rankEligible(lowSpend, demoCards());

        assertThat(ranked).isNotEmpty();
        assertThat(ranked).allMatch(r -> r.breakdown().waiver() == 0);
    }

    @Test
    void loungeNotRequired_givesFullLoungePoints() throws Exception {
        UserPreference noLounge = profile(70000, 25000, SpendCategory.DINING, 1000, false, "cashback");

        List<RecommendationResult> ranked = engine.rankEligible(noLounge, demoCards());

        assertThat(ranked).isNotEmpty();
        assertThat(ranked).allMatch(r -> r.breakdown().lounge() == 15);
    }

    @Test
    void sameInput_givesSameOutput() throws Exception {
        UserPreference demo = profile(70000, 25000, SpendCategory.TRAVEL, 1000, true, "cashback");

        assertThat(engine.rankEligible(demo, demoCards()))
                .isEqualTo(engine.rankEligible(demo, demoCards()));
    }

    @Test
    void equalScores_areOrderedByCardIdAscending() {
        CardProfile b = new CardProfile("CARD-B", "Bank", "B", "Entry", 0, 0, weights(0.5), List.of("cashback"), false, 0, 0, 1, null);
        CardProfile a = new CardProfile("CARD-A", "Bank", "A", "Entry", 0, 0, weights(0.5), List.of("cashback"), false, 0, 0, 1, null);
        UserPreference p = profile(70000, 0, SpendCategory.TRAVEL, 1000, false, "cashback");

        List<RecommendationResult> ranked = engine.rankEligible(p, List.of(b, a));

        assertThat(ranked).extracting(RecommendationResult::cardId).containsExactly("CARD-A", "CARD-B");
    }

    @Test
    void perfectMatch_scoresMaximum100() {
        CardProfile perfect = new CardProfile("CARD-P", "Bank", "P", "Premium", 500, 0, weights(1.0),
                List.of("cashback"), true, 4, 2, 2, 1000);
        UserPreference p = profile(70000, 1000, SpendCategory.TRAVEL, 1000, true, "cashback");

        RecommendationResult only = engine.rankEligible(p, List.of(perfect)).get(0);

        assertThat(only.score()).isEqualTo(100);
    }
}
