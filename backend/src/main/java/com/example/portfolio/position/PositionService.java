package com.example.portfolio.position;

import com.example.portfolio.common.BadRequestException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class PositionService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final TargetPositionRepository repository;

    public PositionService(TargetPositionRepository repository) {
        this.repository = repository;
    }

    public List<TargetPosition> list() {
        return repository.findAllByOrderBySortOrderAscIdAsc();
    }

    /**
     * 用提交的列表整体替换目标持仓。校验：代号唯一、占比在 (0,100]、合计必须为 100%。
     */
    @Transactional
    public List<TargetPosition> replaceAll(PositionListRequest request) {
        List<PositionRequest> rows = request.positions();
        if (rows == null || rows.isEmpty()) {
            throw new BadRequestException("请至少配置一只目标股票");
        }

        Set<String> seen = new HashSet<>();
        BigDecimal sum = BigDecimal.ZERO;
        List<TargetPosition> entities = new ArrayList<>(rows.size());

        for (int i = 0; i < rows.size(); i++) {
            PositionRequest row = rows.get(i);
            String code = normalizeCode(row.stockCode());
            if (!seen.add(code)) {
                throw new BadRequestException("股票代号重复：" + code);
            }
            BigDecimal weight = row.weight().setScale(2, RoundingMode.HALF_UP);
            sum = sum.add(weight);
            entities.add(new TargetPosition(code, weight, normalizeNote(row.note()), i));
        }

        if (sum.compareTo(HUNDRED) != 0) {
            throw new BadRequestException(
                    "目标仓位合计必须为 100%，当前为 " + sum.toPlainString() + "%");
        }

        repository.deleteAllInBatch();
        repository.flush();
        return repository.saveAll(entities);
    }

    private String normalizeCode(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeNote(String note) {
        if (note == null || note.isBlank()) {
            return null;
        }
        return note.trim();
    }
}
