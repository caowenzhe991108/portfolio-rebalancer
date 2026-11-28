package com.example.portfolio.position;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 整表保存目标持仓：前端编辑完一次提交，后端整体校验并替换。
 */
public record PositionListRequest(

        @NotEmpty(message = "请至少配置一只目标股票")
        @Size(max = 100, message = "目标股票最多 100 只")
        List<@Valid PositionRequest> positions
) {
}
