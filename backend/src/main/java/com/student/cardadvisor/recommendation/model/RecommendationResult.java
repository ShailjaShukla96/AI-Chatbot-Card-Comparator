package com.student.cardadvisor.recommendation.model;

import java.util.List;

/**
 * One ranked card. explanation and explanationStatus are filled by the explanation step.
 * explanationStatus is OK (LLM text) or FALLBACK (deterministic text). explanation is never null after that step.
 */
public record RecommendationResult(
        String cardId,
        int rank,
        int score,
        String eligibility,
        Breakdown breakdown,
        List<String> reasons,
        String explanation,
        String explanationStatus,
        CardSummary card) {

    /** Points per criterion. Max: 20 + 30 + 25 + 15 + 10 = 100. */
    public record Breakdown(int annualFee, int spendCategory, int preferredBenefit, int lounge, int waiver) {
    }

    /** Display data for the UI. */
    public record CardSummary(
            String displayName,
            String bank,
            String tier,
            int annualFee,
            int domesticLoungeVisits,
            int internationalLoungeVisits,
            int rewardPointsPerHundred,
            List<String> benefits) {
    }
}
