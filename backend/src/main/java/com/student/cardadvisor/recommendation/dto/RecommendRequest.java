package com.student.cardadvisor.recommendation.dto;

import com.student.cardadvisor.cards.model.SpendCategory;
import com.student.cardadvisor.recommendation.model.UserPreference;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** POST /api/recommend body. Validated at the API edge before scoring. */
public record RecommendRequest(
        @NotNull @Min(0) Integer income,
        @NotNull @Min(0) Integer monthlySpend,
        @NotNull SpendCategory spendFocus,
        @NotNull @Min(0) Integer feeLimit,
        @NotNull Boolean wantsLounge,
        @NotBlank String preferredBenefit) {

    public UserPreference toPreference() {
        return new UserPreference(income, monthlySpend, spendFocus, feeLimit, wantsLounge, preferredBenefit);
    }
}
