package com.example.portfolio.setting;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SettingResponse(
        BigDecimal monthlyTradeTotal,
        BigDecimal reminderThreshold,
        boolean warningActive,
        LocalDateTime updatedAt
) {
}
