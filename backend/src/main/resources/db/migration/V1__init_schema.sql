-- ============================================================
-- 投资组合再平衡工具 · 初始化脚本（Flyway 版本化迁移）
-- 首次启动时自动执行；后续改表请新增 V2__xxx.sql，不要修改本文件
-- ============================================================

-- 目标持仓：每只股票的目标仓位占比
CREATE TABLE IF NOT EXISTS target_position
(
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    stock_code VARCHAR(20)  NOT NULL COMMENT '股票代号',
    weight     DECIMAL(7, 2) NOT NULL COMMENT '目标仓位占比（%）',
    note       VARCHAR(500) NULL COMMENT '备注',
    sort_order INT          NOT NULL DEFAULT 0 COMMENT '展示顺序',
    created_at DATETIME(6)  NOT NULL COMMENT '创建时间',
    updated_at DATETIME(6)  NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_target_position_stock_code (stock_code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '目标持仓配置';

-- 全局设置：单行表，id 固定为 1
CREATE TABLE IF NOT EXISTS account_setting
(
    id                  BIGINT         NOT NULL COMMENT '固定为 1',
    monthly_trade_total DECIMAL(18, 2) NOT NULL DEFAULT 0 COMMENT '本月交易总额',
    reminder_threshold  DECIMAL(18, 2) NOT NULL DEFAULT 0 COMMENT '提醒阈值',
    updated_at          DATETIME(6)    NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '全局设置';

-- 再平衡记录（一次计算对应一条主记录）
CREATE TABLE IF NOT EXISTS rebalance_record
(
    id                     BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
    total_market_value     DECIMAL(18, 2) NOT NULL COMMENT '当前总账户市值',
    total_buy_amount       DECIMAL(18, 2) NOT NULL COMMENT '本次买入合计',
    total_sell_amount      DECIMAL(18, 2) NOT NULL COMMENT '本次卖出合计',
    monthly_trade_total    DECIMAL(18, 2) NOT NULL COMMENT '计算时的本月交易总额快照',
    reminder_threshold     DECIMAL(18, 2) NOT NULL COMMENT '计算时的提醒阈值快照',
    confirmed              TINYINT(1)     NOT NULL DEFAULT 0 COMMENT '是否在额度提醒后确认继续',
    created_at             DATETIME(6)    NOT NULL COMMENT '计算时间',
    PRIMARY KEY (id),
    KEY idx_rebalance_record_created_at (created_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '再平衡计算记录';

-- 再平衡明细（每只股票一行，保存调仓前的数据）
CREATE TABLE IF NOT EXISTS rebalance_item
(
    id                  BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
    record_id           BIGINT         NOT NULL COMMENT '所属记录',
    stock_code          VARCHAR(20)    NOT NULL COMMENT '股票代号',
    target_weight       DECIMAL(7, 2)  NOT NULL COMMENT '目标仓位占比（%）',
    before_market_value DECIMAL(18, 2) NOT NULL COMMENT '调前市值',
    before_weight       DECIMAL(7, 4)  NOT NULL COMMENT '调前仓位占比（%）',
    target_market_value DECIMAL(18, 2) NOT NULL COMMENT '调后目标市值',
    adjust_amount       DECIMAL(18, 2) NOT NULL COMMENT '调仓金额（正数买入，负数卖出）',
    action              VARCHAR(8)     NOT NULL COMMENT 'BUY / SELL / HOLD',
    note                VARCHAR(500)   NULL COMMENT '备注快照',
    sort_order          INT            NOT NULL DEFAULT 0 COMMENT '展示顺序',
    PRIMARY KEY (id),
    KEY idx_rebalance_item_record_id (record_id),
    CONSTRAINT fk_rebalance_item_record FOREIGN KEY (record_id)
        REFERENCES rebalance_record (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '再平衡计算明细';

-- 示例目标仓位：四只标的，合计 100%
INSERT INTO target_position (stock_code, weight, note, sort_order, created_at, updated_at)
VALUES ('600519', 30.00, '白酒龙头', 0, NOW(6), NOW(6)),
       ('000858', 25.00, '浓香型白酒', 1, NOW(6), NOW(6)),
       ('300750', 25.00, '动力电池', 2, NOW(6), NOW(6)),
       ('510300', 20.00, '沪深 300 ETF', 3, NOW(6), NOW(6));

-- 全局设置初始值：本月交易总额 0 元，提醒阈值 1000 元
INSERT INTO account_setting (id, monthly_trade_total, reminder_threshold, updated_at)
VALUES (1, 0.00, 1000.00, NOW(6));
