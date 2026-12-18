package com.student.cardadvisor.recommendation.dto;

import com.student.cardadvisor.recommendation.model.RecommendationResult;
import java.util.List;

/** Top ranked cards with explanations. Empty when no card is eligible. */
public record RecommendResponse(List<RecommendationResult> results) {
}
