package com.example.portfolio.rebalance;

import com.example.portfolio.common.BadRequestException;
import com.example.portfolio.common.NotFoundException;
import com.example.portfolio.position.TargetPosition;
import com.example.portfolio.position.TargetPositionRepository;
import com.example.portfolio.setting.AccountSetting;
import com.example.portfolio.setting.SettingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 再平衡计算：
 * 1. 目标市值 = 当前总市值 × 目标仓位占比；
 * 2. 调仓金额 = 目标市值 − 当前市值（正数买入，负数卖出），按分四舍五入；
 * 3. 舍入产生的分位残差补到最后一行，保证买入总额与卖出总额相等；
 * 4. 月度交易总额低于提醒阈值时先返回提醒，确认后才落库。
 */
@Service
@Transactional(readOnly = true)
public class RebalanceService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final int MONEY_SCALE = 2;
    private static final int WEIGHT_SCALE = 4;

    private final TargetPositionRepository positionRepository;
    private final RebalanceRecordRepository recordRepository;
    private final SettingService settingService;

    public RebalanceService(TargetPositionRepository positionRepository,
                            RebalanceRecordRepository recordRepository,
                            SettingService settingService) {
        this.positionRepository = positionRepository;
        this.recordRepository = recordRepository;
        this.settingService = settingService;
    }

    @Transactional
    public RebalanceResponse calculate(RebalanceRequest request) {
        List<TargetPosition> positions = positionRepository.findAllByOrderBySortOrderAscIdAsc();
        if (positions.isEmpty()) {
            throw new BadRequestException("尚未设置目标持仓，请先在「目标持仓」页面添加股票与仓位占比");
        }

        Map<String, BigDecimal> holdings = normalizeHoldings(request.holdings(), positions);
        BigDecimal total = holdings.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("当前总账户市值必须大于 0");
        }

        AccountSetting setting = settingService.current();
        boolean warningActive = setting.getMonthlyTradeTotal()
                .compareTo(setting.getReminderThreshold()) < 0;
        if (warningActive && !Boolean.TRUE.equals(request.confirm())) {
            return RebalanceResponse.warning(
                    buildConfirmMessage(setting.getMonthlyTradeTotal()),
                    setting.getMonthlyTradeTotal(),
                    setting.getReminderThreshold());
        }

        List<RebalanceItem> items = buildItems(positions, holdings, total);
        BigDecimal totalBuy = BigDecimal.ZERO;
        BigDecimal totalSell = BigDecimal.ZERO;
        for (RebalanceItem item : items) {
            if (item.getAdjustAmount().signum() > 0) {
                totalBuy = totalBuy.add(item.getAdjustAmount());
            } else if (item.getAdjustAmount().signum() < 0) {
                totalSell = totalSell.add(item.getAdjustAmount().abs());
            }
        }

        RebalanceRecord record = new RebalanceRecord();
        record.setTotalMarketValue(total);
        record.setTotalBuyAmount(totalBuy.setScale(MONEY_SCALE, RoundingMode.HALF_UP));
        record.setTotalSellAmount(totalSell.setScale(MONEY_SCALE, RoundingMode.HALF_UP));
        record.setMonthlyTradeTotal(setting.getMonthlyTradeTotal());
        record.setReminderThreshold(setting.getReminderThreshold());
        record.setConfirmed(Boolean.TRUE.equals(request.confirm()));
        items.forEach(record::addItem);

        RebalanceRecord saved = recordRepository.save(record);
        return RebalanceResponse.success(
                saved.getMonthlyTradeTotal(), saved.getReminderThreshold(), toResponse(saved));
    }

    public List<RebalanceRecordResponse> listRecords() {
        return recordRepository.findTop50ByOrderByCreatedAtDescIdDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    public RebalanceRecordResponse getRecord(Long id) {
        return toResponse(findRecord(id));
    }

    @Transactional
    public void deleteRecord(Long id) {
        recordRepository.delete(findRecord(id));
    }

    private RebalanceRecord findRecord(Long id) {
        return recordRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("再平衡记录不存在：" + id));
    }

    /**
     * 校验用户输入：代号统一大写，不允许重复、不允许目标之外的股票；未填写的目标股票按 0 处理。
     */
    private Map<String, BigDecimal> normalizeHoldings(List<HoldingRequest> holdings,
                                                      List<TargetPosition> positions) {
        Map<String, BigDecimal> provided = new LinkedHashMap<>();
        if (holdings != null) {
            for (HoldingRequest holding : holdings) {
                String code = holding.stockCode().trim().toUpperCase(Locale.ROOT);
                if (provided.containsKey(code)) {
                    throw new BadRequestException("股票 " + code + " 出现了多次，请合并后再计算");
                }
                BigDecimal value = holding.marketValue();
                if (value == null) {
                    throw new BadRequestException("股票 " + code + " 的市值不能为空");
                }
                provided.put(code, value.setScale(MONEY_SCALE, RoundingMode.HALF_UP));
            }
        }

        Set<String> targetCodes = positions.stream()
                .map(TargetPosition::getStockCode)
                .collect(Collectors.toSet());
        for (String code : provided.keySet()) {
            if (!targetCodes.contains(code)) {
                throw new BadRequestException("股票 " + code + " 不在目标持仓中，请先维护目标仓位");
            }
        }

        Map<String, BigDecimal> result = new LinkedHashMap<>();
        for (String code : targetCodes) {
            result.put(code, provided.getOrDefault(code, BigDecimal.ZERO.setScale(MONEY_SCALE)));
        }
        return result;
    }

    private List<RebalanceItem> buildItems(List<TargetPosition> positions,
                                           Map<String, BigDecimal> holdings,
                                           BigDecimal total) {
        List<RebalanceItem> items = new ArrayList<>(positions.size());
        BigDecimal sumAdjust = BigDecimal.ZERO;
        int index = 0;
        for (TargetPosition position : positions) {
            BigDecimal before = holdings.getOrDefault(
                    position.getStockCode(), BigDecimal.ZERO.setScale(MONEY_SCALE));
            BigDecimal beforeWeight = before.multiply(HUNDRED)
                    .divide(total, WEIGHT_SCALE, RoundingMode.HALF_UP);
            BigDecimal targetValue = total.multiply(position.getWeight())
                    .divide(HUNDRED, 6, RoundingMode.HALF_UP);
            BigDecimal adjust = targetValue.subtract(before).setScale(MONEY_SCALE, RoundingMode.HALF_UP);

            RebalanceItem item = new RebalanceItem();
            item.setStockCode(position.getStockCode());
            item.setTargetWeight(position.getWeight());
            item.setBeforeMarketValue(before);
            item.setBeforeWeight(beforeWeight);
            item.setAdjustAmount(adjust);
            item.setTargetMarketValue(before.add(adjust));
            item.setNote(position.getNote());
            item.setSortOrder(index++);
            items.add(item);
            sumAdjust = sumAdjust.add(adjust);
        }

        BigDecimal residual = sumAdjust.negate();
        if (residual.signum() != 0) {
            RebalanceItem last = items.get(items.size() - 1);
            BigDecimal adjusted = last.getAdjustAmount().add(residual)
                    .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
            last.setAdjustAmount(adjusted);
            last.setTargetMarketValue(last.getBeforeMarketValue().add(adjusted));
        }

        for (RebalanceItem item : items) {
            int sign = item.getAdjustAmount().signum();
            item.setAction(sign > 0 ? TradeAction.BUY : sign < 0 ? TradeAction.SELL : TradeAction.HOLD);
        }
        return items;
    }

    private String buildConfirmMessage(BigDecimal monthlyTradeTotal) {
        return "当前额度已达 ¥" + monthlyTradeTotal.setScale(MONEY_SCALE, RoundingMode.HALF_UP).toPlainString()
                + "，需避免超额扣费，是否继续计算？";
    }

    private RebalanceRecordResponse toResponse(RebalanceRecord record) {
        List<RebalanceItemResponse> items = record.getItems().stream()
                .map(item -> new RebalanceItemResponse(
                        item.getId(),
                        item.getStockCode(),
                        item.getTargetWeight(),
                        item.getBeforeMarketValue(),
                        item.getBeforeWeight(),
                        item.getTargetMarketValue(),
                        item.getAdjustAmount(),
                        item.getAction().name(),
                        item.getNote()))
                .toList();
        return new RebalanceRecordResponse(
                record.getId(),
                record.getTotalMarketValue(),
                record.getTotalBuyAmount(),
                record.getTotalSellAmount(),
                record.getMonthlyTradeTotal(),
                record.getReminderThreshold(),
                record.isConfirmed(),
                record.getCreatedAt(),
                items);
    }
}
