package com.student.cardadvisor.recommendation;

import com.student.cardadvisor.cards.model.CardProfile;
import com.student.cardadvisor.recommendation.model.RecommendationResult;
import com.student.cardadvisor.recommendation.model.RecommendationResult.Breakdown;
import com.student.cardadvisor.recommendation.model.RecommendationResult.CardSummary;
import com.student.cardadvisor.recommendation.model.UserPreference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Deterministic eligibility gate, scoring, and ranking. No randomness, no clock, no LLM.
 * Weights: annual fee 20, spend category 30, preferred benefit 25, lounge 15, waiver 10.
 * Reason text is plain language for display only; it does not affect any points.
 */
@Component
public class ScoringEngine {

    static final String ELIGIBLE = "ELIGIBLE";
    static final int FEE_POINTS = 20;
    static final int SPEND_POINTS = 30;
    static final int BENEFIT_POINTS = 25;
    static final int LOUNGE_POINTS = 15;
    static final int WAIVER_POINTS = 10;

    /** Returns every eligible card, ranked by score (desc), then cardId (asc). Ranks start at 1. */
    public List<RecommendationResult> rankEligible(UserPreference pref, List<CardProfile> cards) {
        List<RecommendationResult> scored = new ArrayList<>();
        for (CardProfile card : cards) {
            if (pref.income() < card.minIncome()) {
                continue; // eligibility gate: ineligible cards never reach scoring or output
            }
            scored.add(score(pref, card));
        }
        scored.sort(Comparator.comparingInt(RecommendationResult::score).reversed()
                .thenComparing(RecommendationResult::cardId));

        List<RecommendationResult> ranked = new ArrayList<>();
        for (int i = 0; i < scored.size(); i++) {
            RecommendationResult r = scored.get(i);
            ranked.add(new RecommendationResult(r.cardId(), i + 1, r.score(), r.eligibility(),
                    r.breakdown(), r.reasons(), null, null, r.card()));
        }
        return List.copyOf(ranked);
    }

    private RecommendationResult score(UserPreference pref, CardProfile card) {
        int feePts = card.annualFee() <= pref.feeLimit() ? FEE_POINTS : 0;
        String feeReason = card.annualFee() <= pref.feeLimit()
                ? "Annual fee of " + inr(card.annualFee()) + " is within your " + inr(pref.feeLimit()) + " limit."
                : "Annual fee of " + inr(card.annualFee()) + " is above your " + inr(pref.feeLimit()) + " limit.";

        int spendPts = (int) Math.round(SPEND_POINTS * card.spendCategoryWeights().get(pref.spendFocus()));
        String spendReason = "Spend fit for " + pref.spendFocus().jsonValue() + " is " + spendLevel(spendPts) + ".";

        boolean hasBenefit = card.benefits().contains(pref.preferredBenefit());
        int benefitPts = hasBenefit ? BENEFIT_POINTS : 0;
        String benefitReason = hasBenefit
                ? "Includes your preferred benefit: " + pref.preferredBenefit() + "."
                : "Does not list your preferred benefit: " + pref.preferredBenefit() + ".";

        int loungePts = (!pref.wantsLounge() || card.loungeAccess()) ? LOUNGE_POINTS : 0;
        String loungeReason;
        if (!pref.wantsLounge()) {
            loungeReason = "Airport lounge access was not required.";
        } else if (card.loungeAccess()) {
            loungeReason = "Includes airport lounge access: " + card.loungeDomesticVisits() + " domestic and "
                    + card.loungeInternationalVisits() + " international visits a year.";
        } else {
            loungeReason = "No airport lounge access, which you asked for.";
        }

        long annualSpend = pref.monthlySpend() * 12L;
        int waiverPts = (card.waiverThreshold() != null && annualSpend >= card.waiverThreshold()) ? WAIVER_POINTS : 0;
        String waiverReason;
        if (card.waiverThreshold() == null) {
            waiverReason = "No annual fee waiver rule.";
        } else if (waiverPts > 0) {
            waiverReason = "Your annual spend of " + inr(annualSpend) + " meets the "
                    + inr(card.waiverThreshold()) + " waiver threshold.";
        } else {
            waiverReason = "Your annual spend of " + inr(annualSpend) + " is below the "
                    + inr(card.waiverThreshold()) + " waiver threshold.";
        }

        int total = feePts + spendPts + benefitPts + loungePts + waiverPts;
        CardSummary summary = new CardSummary(card.name(), card.provider(), card.tier(), card.annualFee(),
                card.loungeDomesticVisits(), card.loungeInternationalVisits(), card.rewardPointsPerHundred(),
                card.benefits());
        return new RecommendationResult(card.cardId(), 0, total, ELIGIBLE,
                new Breakdown(feePts, spendPts, benefitPts, loungePts, waiverPts),
                List.of(feeReason, spendReason, benefitReason, loungeReason, waiverReason),
                null, null, summary);
    }

    /** Plain label from the spend points. Same thresholds the UI uses for its comparison. */
    static String spendLevel(int spendPts) {
        if (spendPts >= 21) {
            return "strong";
        }
        if (spendPts >= 12) {
            return "moderate";
        }
        return "limited";
    }

    /** Indian digit grouping with the rupee sign, e.g. 300000 -> ₹3,00,000. */
    static String inr(long amount) {
        String digits = Long.toString(Math.abs(amount));
        String grouped;
        if (digits.length() <= 3) {
            grouped = digits;
        } else {
            String head = digits.substring(0, digits.length() - 3);
            String tail = digits.substring(digits.length() - 3);
            StringBuilder sb = new StringBuilder();
            int first = head.length() % 2;
            if (first > 0) {
                sb.append(head, 0, first);
            }
            for (int i = first; i < head.length(); i += 2) {
                if (sb.length() > 0) {
                    sb.append(',');
                }
                sb.append(head, i, i + 2);
            }
            grouped = sb + "," + tail;
        }
        return (amount < 0 ? "-" : "") + "₹" + grouped;
    }
}
