package com.example.portfolio.rebalance;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record RebalanceRecordResponse(
        Long id,
        BigDecimal totalMarketValue,
        BigDecimal totalBuyAmount,
        BigDecimal totalSellAmount,
        BigDecimal monthlyTradeTotal,
        BigDecimal reminderThreshold,
        boolean confirmed,
        LocalDateTime createdAt,
        List<RebalanceItemResponse> items
) {
}
