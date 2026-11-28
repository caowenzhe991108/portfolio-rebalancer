package com.example.portfolio.rebalance;

import java.math.BigDecimal;

/**
 * 计算接口响应：
 * - requiresConfirmation=true 时表示触发了额度提醒，本次尚未计算/落库，前端确认后带 confirm=true 重试；
 * - requiresConfirmation=false 时 record 为本次已保存的计算结果。
 */
public record RebalanceResponse(
        boolean requiresConfirmation,
        String confirmMessage,
        BigDecimal monthlyTradeTotal,
        BigDecimal reminderThreshold,
        RebalanceRecordResponse record
) {

    public static RebalanceResponse warning(String message, BigDecimal monthlyTotal, BigDecimal threshold) {
        return new RebalanceResponse(true, message, monthlyTotal, threshold, null);
    }

    public static RebalanceResponse success(BigDecimal monthlyTotal, BigDecimal threshold,
                                            RebalanceRecordResponse record) {
        return new RebalanceResponse(false, null, monthlyTotal, threshold, record);
    }
}
