package com.student.cardadvisor.cards.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/** The six fixed spend categories. JSON values are lowercase and case-sensitive. */
public enum SpendCategory {
    TRAVEL("travel"),
    SHOPPING("shopping"),
    DINING("dining"),
    FUEL("fuel"),
    GROCERIES("groceries"),
    ONLINE("online");

    private final String jsonValue;

    SpendCategory(String jsonValue) {
        this.jsonValue = jsonValue;
    }

    @JsonValue
    public String jsonValue() {
        return jsonValue;
    }

    @JsonCreator
    public static SpendCategory fromJsonValue(String raw) {
        for (SpendCategory c : values()) {
            if (c.jsonValue.equals(raw)) {
                return c;
            }
        }
        throw new IllegalArgumentException("Unknown spend category: " + raw);
    }
}
