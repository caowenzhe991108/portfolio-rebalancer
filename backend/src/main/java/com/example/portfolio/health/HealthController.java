package com.example.portfolio.health;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * 前端「概览」页调用的健康检查接口，同时验证数据库连通性。
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private static final Logger log = LoggerFactory.getLogger(HealthController.class);
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/health")
    public HealthResponse health() {
        String database = "DOWN";
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            if (result != null && result == 1) {
                database = "UP";
            }
        } catch (Exception ex) {
            log.warn("数据库连通性检查失败: {}", ex.getMessage());
        }

        return new HealthResponse(
                "UP".equals(database) ? "UP" : "DEGRADED",
                database,
                "portfolio-rebalancer",
                OffsetDateTime.now(ZONE).toString()
        );
    }

    public record HealthResponse(String status, String database, String app, String timestamp) {
    }
}
