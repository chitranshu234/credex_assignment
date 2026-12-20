package com.meterline.tokentrim.engine;

import java.math.BigDecimal;

public record LeverBreakdown(
        BigDecimal modelDowngradeSavingsUsd,
        BigDecimal routingSavingsUsd,
        BigDecimal promptCachingSavingsUsd,
        BigDecimal batchPricingSavingsUsd,
        BigDecimal meterlineCommittedSavingsUsd
) {
    public BigDecimal totalDirectSavingsUsd() {
        return modelDowngradeSavingsUsd
                .add(routingSavingsUsd)
                .add(promptCachingSavingsUsd)
                .add(batchPricingSavingsUsd);
    }
}
