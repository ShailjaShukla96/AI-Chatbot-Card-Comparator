package com.student.cardadvisor.recommendation;

import com.student.cardadvisor.cards.CardCatalogService;
import com.student.cardadvisor.recommendation.model.RecommendationResult;
import com.student.cardadvisor.recommendation.model.UserPreference;
import java.util.List;
import org.springframework.stereotype.Service;

/** Returns the top 3 eligible cards for a profile. Deterministic, no LLM. */
@Service
public class RecommendationService {

    static final int TOP_N = 3;

    private final CardCatalogService catalog;
    private final ScoringEngine scoringEngine;

    public RecommendationService(CardCatalogService catalog, ScoringEngine scoringEngine) {
        this.catalog = catalog;
        this.scoringEngine = scoringEngine;
    }

    public List<RecommendationResult> recommend(UserPreference preference) {
        return scoringEngine.rankEligible(preference, catalog.allCards()).stream().limit(TOP_N).toList();
    }
}
