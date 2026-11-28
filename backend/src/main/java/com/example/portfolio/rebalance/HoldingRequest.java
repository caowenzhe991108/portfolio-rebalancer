package com.example.portfolio.rebalance;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 用户输入的某只股票当前市值。
 */
public record HoldingRequest(

        @NotBlank(message = "股票代号不能为空")
        @Size(max = 20, message = "股票代号最多 20 个字符")
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "股票代号只能包含字母、数字、点、下划线或短横线")
        String stockCode,

        @NotNull(message = "市值不能为空")
        @DecimalMin(value = "0.00", message = "市值不能为负数")
        @Digits(integer = 16, fraction = 2, message = "市值最多两位小数")
        BigDecimal marketValue
) {
}
