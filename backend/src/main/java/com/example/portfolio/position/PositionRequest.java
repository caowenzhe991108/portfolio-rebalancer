package com.example.portfolio.position;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 单条目标持仓的入参：股票代号、仓位占比（%）、备注。
 */
public record PositionRequest(

        @NotBlank(message = "股票代号不能为空")
        @Size(max = 20, message = "股票代号最多 20 个字符")
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "股票代号只能包含字母、数字、点、下划线或短横线")
        String stockCode,

        @NotNull(message = "仓位占比不能为空")
        @DecimalMin(value = "0.01", message = "仓位占比必须大于 0")
        @DecimalMax(value = "100.00", message = "仓位占比不能超过 100")
        @Digits(integer = 3, fraction = 2, message = "仓位占比最多两位小数")
        BigDecimal weight,

        @Size(max = 500, message = "备注最多 500 个字符")
        String note
) {
}
