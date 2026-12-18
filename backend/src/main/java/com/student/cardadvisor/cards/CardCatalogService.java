package com.student.cardadvisor.cards;

import com.student.cardadvisor.cards.model.CardProfile;
import com.student.cardadvisor.cards.model.SpendCategory;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

/** Loads and validates the demo card catalog from cards.json at startup. */
@Service
public class CardCatalogService implements InitializingBean {

    static final int EXPECTED_CARDS = 8;
    static final int EXPECTED_BANKS = 3;

    private final ObjectMapper objectMapper;
    private List<CardProfile> cards = List.of();

    public CardCatalogService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterPropertiesSet() throws IOException {
        ClassPathResource resource = new ClassPathResource("cards.json");
        try (InputStream in = resource.getInputStream()) {
            cards = List.copyOf(Arrays.asList(objectMapper.readValue(in, CardProfile[].class)));
        }
        validate(cards);
    }

    public List<CardProfile> allCards() {
        return cards;
    }

    static void validate(List<CardProfile> cards) {
        if (cards.size() != EXPECTED_CARDS) {
            throw new IllegalStateException("cards.json must contain " + EXPECTED_CARDS + " cards, found " + cards.size());
        }
        Set<String> banks = new HashSet<>();
        Set<String> ids = new HashSet<>();
        for (CardProfile card : cards) {
            if (!ids.add(card.cardId())) {
                throw new IllegalStateException("cards.json has a duplicate cardId: " + card.cardId());
            }
            banks.add(card.provider());
            if (card.spendCategoryWeights() == null) {
                throw new IllegalStateException("cards.json card " + card.cardId() + " has no spendCategoryWeights");
            }
            for (SpendCategory category : SpendCategory.values()) {
                Double weight = card.spendCategoryWeights().get(category);
                if (weight == null || weight < 0.0 || weight > 1.0) {
                    throw new IllegalStateException("cards.json card " + card.cardId()
                            + " needs a weight between 0 and 1 for " + category.jsonValue());
                }
            }
        }
        if (banks.size() != EXPECTED_BANKS) {
            throw new IllegalStateException("cards.json must use " + EXPECTED_BANKS + " banks, found " + banks.size());
        }
    }
}
