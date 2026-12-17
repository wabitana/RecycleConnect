package com.recycleconnect.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

public final class DataSourceProvider {
    private static final Logger log = LoggerFactory.getLogger(DataSourceProvider.class);

    private DataSourceProvider() {
    }

    public static HikariDataSource createDataSource(AppConfig config) {
        ParsedDbConfig parsed = parseConnection(config.getDbUrl(), config.getDbUsername(), config.getDbPassword());
        HikariConfig hikari = new HikariConfig();
        hikari.setJdbcUrl(parsed.jdbcUrl());

        if (parsed.username() != null && !parsed.username().isBlank()) {
            hikari.setUsername(parsed.username());
        }
        if (parsed.password() != null && !parsed.password().isBlank()) {
            hikari.setPassword(parsed.password());
        }
        if (parsed.jdbcUrl().startsWith("jdbc:postgresql:")) {
            hikari.setDriverClassName("org.postgresql.Driver");
            hikari.addDataSourceProperty("sslmode", parsed.jdbcUrl().contains("sslmode=")
                    ? extractSslMode(parsed.jdbcUrl())
                    : "require");
        }

        hikari.setMaximumPoolSize(config.getDbPoolMaxSize());
        hikari.setMinimumIdle(config.getDbPoolMinIdle());
        hikari.setConnectionTimeout(20000);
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

    static ParsedDbConfig parseConnection(String rawUrl, String envUser, String envPass) {
        String username = envUser;
        String password = envPass;
        String jdbcUrl = rawUrl.trim();

        if (jdbcUrl.startsWith("postgres://") || jdbcUrl.startsWith("postgresql://")) {
            URI uri = URI.create(jdbcUrl);
            String userInfo = uri.getRawUserInfo();
            if (userInfo != null && !userInfo.isBlank()) {
                int colon = userInfo.indexOf(':');
                String uriUser = colon >= 0 ? userInfo.substring(0, colon) : userInfo;
                String uriPass = colon >= 0 ? userInfo.substring(colon + 1) : "";
                if (username == null || username.isBlank()) {
                    username = URLDecoder.decode(uriUser, StandardCharsets.UTF_8);
                }
                if (password == null || password.isBlank()) {
                    password = URLDecoder.decode(uriPass, StandardCharsets.UTF_8);
                }
            }
            String host = uri.getHost();
            int port = uri.getPort();
            String path = uri.getPath() != null ? uri.getPath() : "";
            String query = uri.getRawQuery();
            StringBuilder rebuilt = new StringBuilder("jdbc:postgresql://").append(host);
            if (port > 0) {
                rebuilt.append(':').append(port);
            }
            rebuilt.append(path);
            if (query != null && !query.isBlank()) {
                // Convert libpq channel_binding=require to pgjdbc compatible or strip unknown params safely
                String normalizedQuery = query
                        .replace("channel_binding=require", "channelBinding=require")
                        .replace("channel_binding=prefer", "channelBinding=prefer")
                        .replace("channel_binding=disable", "channelBinding=disable");
                rebuilt.append('?').append(normalizedQuery);
            }
            jdbcUrl = rebuilt.toString();
        }

        return new ParsedDbConfig(jdbcUrl, username, password);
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

    record ParsedDbConfig(String jdbcUrl, String username, String password) {
    }
}
