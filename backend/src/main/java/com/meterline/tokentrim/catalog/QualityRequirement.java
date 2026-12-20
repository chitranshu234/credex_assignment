package com.meterline.tokentrim.catalog;

public enum QualityRequirement {
    MUST_STAY_FRONTIER("Must stay frontier"),
    GOOD_ENOUGH("Good enough is fine"),
    CHEAPEST_THAT_WORKS("Cheapest that works");

    private final String label;

    QualityRequirement(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
