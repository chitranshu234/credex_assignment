package com.meterline.tokentrim.catalog;

public enum QualityTier {
    FLAGSHIP("Frontier Flagship"),
    MID_TIER("Mid-Tier Workhorse"),
    SMALL("Small / High-Efficiency");

    private final String label;

    QualityTier(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
