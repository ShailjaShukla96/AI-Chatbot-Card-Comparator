package com.student.cardadvisor.recommendation.model;

import com.student.cardadvisor.cards.model.SpendCategory;

/** The user's profile input inside the backend. monthlySpend is used only by the waiver rule. */
public record UserPreference(
        int income,
        int monthlySpend,
        SpendCategory spendFocus,
        int feeLimit,
        boolean wantsLounge,
        String preferredBenefit) {
}
