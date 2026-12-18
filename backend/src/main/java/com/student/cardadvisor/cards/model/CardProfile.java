package com.student.cardadvisor.cards.model;

import java.util.List;
import java.util.Map;

/**
 * One fictional card from cards.json.
 * waiverThreshold is the annual spend needed to waive the annual fee; null means no waiver.
 * Display fields (tier, lounge visits, reward rate) are for presentation only and never affect scoring.
 */
public record CardProfile(
        String cardId,
        String provider,
        String name,
        String tier,
        int annualFee,
        int minIncome,
        Map<SpendCategory, Double> spendCategoryWeights,
        List<String> benefits,
        boolean loungeAccess,
        int loungeDomesticVisits,
        int loungeInternationalVisits,
        int rewardPointsPerHundred,
        Integer waiverThreshold) {
}
