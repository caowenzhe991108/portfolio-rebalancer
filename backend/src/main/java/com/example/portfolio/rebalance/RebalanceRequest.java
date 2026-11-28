package com.example.portfolio.rebalance;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 再平衡计算入参。confirm=true 表示用户已在额度提醒弹窗中选择「继续计算」。
 */
public record RebalanceRequest(

        @NotEmpty(message = "请至少输入一只股票的当前市值")
        @Size(max = 100, message = "一次最多计算 100 只股票")
        List<@Valid HoldingRequest> holdings,

        Boolean confirm
) {
}
