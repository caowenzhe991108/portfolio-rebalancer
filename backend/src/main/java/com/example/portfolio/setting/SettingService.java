package com.example.portfolio.setting;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@Transactional(readOnly = true)
public class SettingService {

    private final AccountSettingRepository repository;

    public SettingService(AccountSettingRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public SettingResponse get() {
        return toResponse(current());
    }

    @Transactional
    public SettingResponse update(SettingRequest request) {
        AccountSetting setting = current();
        setting.setMonthlyTradeTotal(request.monthlyTradeTotal().setScale(2, RoundingMode.HALF_UP));
        setting.setReminderThreshold(request.reminderThreshold().setScale(2, RoundingMode.HALF_UP));
        // saveAndFlush 确保 @PreUpdate 已执行，响应里的 updatedAt 才是本次更新时间
        return toResponse(repository.saveAndFlush(setting));
    }

    /**
     * 读取单例设置；数据被误删时自动补一条默认记录。
     */
    public AccountSetting current() {
        return repository.findById(AccountSetting.SINGLETON_ID)
                .orElseGet(() -> repository.save(new AccountSetting(
                        AccountSetting.SINGLETON_ID, BigDecimal.ZERO, BigDecimal.ZERO)));
    }

    private SettingResponse toResponse(AccountSetting setting) {
        boolean warningActive = setting.getMonthlyTradeTotal()
                .compareTo(setting.getReminderThreshold()) > 0;
        return new SettingResponse(
                setting.getMonthlyTradeTotal(),
                setting.getReminderThreshold(),
                warningActive,
                setting.getUpdatedAt()
        );
    }
}
