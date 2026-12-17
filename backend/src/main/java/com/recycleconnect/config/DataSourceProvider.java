package com.recycleconnect.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;

public final class DataSourceProvider {
    private static final Logger log = LoggerFactory.getLogger(DataSourceProvider.class);

    private DataSourceProvider() {
    }

    public static HikariDataSource createDataSource(AppConfig config) {
        String jdbcUrl = normalizeJdbcUrl(config.getDbUrl());
        HikariConfig hikari = new HikariConfig();
        hikari.setJdbcUrl(jdbcUrl);

        if (!config.getDbUsername().isBlank()) {
            hikari.setUsername(config.getDbUsername());
        }
        if (!config.getDbPassword().isBlank()) {
            hikari.setPassword(config.getDbPassword());
        }
        if (jdbcUrl.startsWith("jdbc:postgresql:")) {
            hikari.setDriverClassName("org.postgresql.Driver");
            hikari.addDataSourceProperty("sslmode", jdbcUrl.contains("sslmode=") ? extractSslMode(jdbcUrl) : "require");
        }

        hikari.setMaximumPoolSize(config.getDbPoolMaxSize());
        hikari.setMinimumIdle(config.getDbPoolMinIdle());
        hikari.setConnectionTimeout(15000);
        hikari.setIdleTimeout(300000);
        hikari.setMaxLifetime(900000);
        hikari.setPoolName("RecycleConnectPool");
        hikari.setConnectionTestQuery("SELECT 1");

        log.info("Initializing database pool (maxSize={}, env={})", config.getDbPoolMaxSize(), config.getAppEnv());
        return new HikariDataSource(hikari);
    }

    public static boolean isHealthy(DataSource dataSource) {
        try (var conn = dataSource.getConnection();
             var stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT 1")) {
            return rs.next();
        } catch (Exception ex) {
            log.warn("Database health check failed: {}", ex.getMessage());
            return false;
        }
    }

    private static String normalizeJdbcUrl(String url) {
        if (url.startsWith("postgres://") || url.startsWith("postgresql://")) {
            // Support converting standard Neon libpq URI to JDBC if needed
            String withoutScheme = url.replaceFirst("^postgres(ql)?://", "");
            return "jdbc:postgresql://" + withoutScheme;
        }
        return url;
    }

    private static String extractSslMode(String url) {
        int idx = url.indexOf("sslmode=");
        if (idx < 0) {
            return "require";
        }
        String rest = url.substring(idx + 8);
        int amp = rest.indexOf('&');
        return amp >= 0 ? rest.substring(0, amp) : rest;
    }
}
