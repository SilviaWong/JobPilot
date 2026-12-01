package com.jobpilot.jobpilotserver.common.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;

/**
 * 启动期轻量表结构补齐器：确保已有 SQLite 数据库自动补齐新增的增量表（如 company_notes）
 */
@Component
public class SchemaEnsureInitializer {
    private static final Logger log = LoggerFactory.getLogger(SchemaEnsureInitializer.class);
    private final DataSource dataSource;

    public SchemaEnsureInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @PostConstruct
    public void ensureIncrementalTables() {
        String sql = """
                CREATE TABLE IF NOT EXISTS "company_notes" (
                    "companyName" TEXT NOT NULL PRIMARY KEY,
                    "businessModel" TEXT,
                    "riskChecklist" TEXT,
                    "interviewPrep" TEXT,
                    "offerNotes" TEXT,
                    "aiBrief" TEXT,
                    "createdAt" DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    "updatedAt" DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """;
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (Exception e) {
            log.warn("Failed to ensure incremental table company_notes: {}", e.getMessage());
        }
    }
}
