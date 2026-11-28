package com.example.portfolio.rebalance;

import java.math.BigDecimal;

public record RebalanceItemResponse(
        Long id,
        String stockCode,
        BigDecimal targetWeight,
        BigDecimal beforeMarketValue,
        BigDecimal beforeWeight,
        BigDecimal targetMarketValue,
        BigDecimal adjustAmount,
        String action,
        String note
) {
}
