package com.example.portfolio.setting;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record SettingRequest(

        @NotNull(message = "月度交易总额不能为空")
        @DecimalMin(value = "0.00", message = "月度交易总额不能为负数")
        @Digits(integer = 16, fraction = 2, message = "金额最多两位小数")
        BigDecimal monthlyTradeTotal,

        @NotNull(message = "提醒阈值不能为空")
        @DecimalMin(value = "0.00", message = "提醒阈值不能为负数")
        @Digits(integer = 16, fraction = 2, message = "金额最多两位小数")
        BigDecimal reminderThreshold
) {
}
