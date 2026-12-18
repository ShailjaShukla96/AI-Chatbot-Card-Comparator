package com.student.cardadvisor.recommendation;

import com.student.cardadvisor.ai.ExplanationService;
import com.student.cardadvisor.recommendation.dto.RecommendRequest;
import com.student.cardadvisor.recommendation.dto.RecommendResponse;
import com.student.cardadvisor.recommendation.model.RecommendationResult;
import com.student.cardadvisor.recommendation.model.UserPreference;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Deterministic ranking first, then explanation-only text. Protected by bearer token. */
@RestController
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final ExplanationService explanationService;

    public RecommendationController(RecommendationService recommendationService,
                                    ExplanationService explanationService) {
        this.recommendationService = recommendationService;
        this.explanationService = explanationService;
    }

    @PostMapping("/api/recommend")
    public RecommendResponse recommend(@Valid @RequestBody RecommendRequest request) {
        UserPreference preference = request.toPreference();
        List<RecommendationResult> top = recommendationService.recommend(preference);
        return new RecommendResponse(explanationService.explain(preference, top));
    }
}
