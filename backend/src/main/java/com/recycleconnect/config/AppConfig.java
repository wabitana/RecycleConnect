package com.recycleconnect.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class AppConfig {
    private final Map<String, String> dotenvValues = new HashMap<>();

    public AppConfig() {
        loadDotEnvIfPresent(Path.of(".env"));
        loadDotEnvIfPresent(Path.of("backend/.env"));
    }

    private void loadDotEnvIfPresent(Path path) {
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            return;
        }
        try {
            for (String rawLine : Files.readAllLines(path)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int idx = line.indexOf('=');
                if (idx > 0) {
                    String key = line.substring(0, idx).trim();
                    String val = line.substring(idx + 1).trim();
                    if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
                        val = val.substring(1, val.length() - 1);
                    }
                    dotenvValues.putIfAbsent(key, val);
                }
            }
        } catch (IOException ignored) {
        }
    }

    public String get(String key, String defaultValue) {
        String env = System.getenv(key);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        String prop = System.getProperty(key);
        if (prop != null && !prop.isBlank()) {
            return prop.trim();
        }
        String dot = dotenvValues.get(key);
        if (dot != null && !dot.isBlank()) {
            return dot;
        }
        return defaultValue;
    }

    public String getRequired(String key) {
        String val = get(key, null);
        if (val == null || val.isBlank()) {
            throw new IllegalStateException("Missing required environment variable: " + key);
        }
        return val;
    }

    public String getDbUrl() {
        String url = get("DB_URL", null);
        if (url != null && !url.isBlank()) {
            return url;
        }
        String pooled = get("DATABASE_URL_POOLED", null);
        if (pooled != null && !pooled.isBlank()) {
            return pooled;
        }
        String direct = get("DATABASE_URL", null);
        if (direct != null && !direct.isBlank()) {
            return direct;
        }
        throw new IllegalStateException("Missing required environment variable: DB_URL, DATABASE_URL_POOLED, or DATABASE_URL");
    }

    public String getDbUsername() {
        return get("DB_USERNAME", "");
    }

    public String getDbPassword() {
        return get("DB_PASSWORD", "");
    }

    public String getFrontendOrigin() {
        return get("FRONTEND_ORIGIN", "http://localhost:5173");
    }

    public boolean isSessionCookieSecure() {
        return Boolean.parseBoolean(get("SESSION_COOKIE_SECURE", "false"));
    }

    public String getUploadDirectory() {
        return get("UPLOAD_DIRECTORY", "./uploads");
    }

    public long getMaxUploadBytes() {
        long mb = Long.parseLong(get("MAX_UPLOAD_SIZE_MB", "10"));
        return mb * 1024L * 1024L;
    }

    public String getAppEnv() {
        return get("APP_ENV", "development");
    }

    public int getDbPoolMaxSize() {
        return Integer.parseInt(get("DB_POOL_MAX_SIZE", "10"));
    }

    public int getDbPoolMinIdle() {
        return Integer.parseInt(get("DB_POOL_MIN_IDLE", "2"));
    }

    public String getAdminBootstrapEmail() {
        return get("ADMIN_BOOTSTRAP_EMAIL", "admin@recycleconnect.et");
    }

    public String getAdminBootstrapPassword() {
        return get("ADMIN_BOOTSTRAP_PASSWORD", "");
    }

    public String getAdminBootstrapName() {
        return get("ADMIN_BOOTSTRAP_NAME", "System Administrator");
    }

    public boolean isSmtpEnabled() {
        return Boolean.parseBoolean(get("SMTP_ENABLED", "false"))
                && !getSmtpUsername().isBlank()
                && !getSmtpPassword().isBlank();
    }

    public String getSmtpHost() {
        return get("SMTP_HOST", "smtp.gmail.com");
    }

    public int getSmtpPort() {
        return Integer.parseInt(get("SMTP_PORT", "587"));
    }

    public String getSmtpUsername() {
        return get("SMTP_USERNAME", "");
    }

    public String getSmtpPassword() {
        return get("SMTP_PASSWORD", "");
    }

    public String getSmtpFromEmail() {
        String from = get("SMTP_FROM_EMAIL", "");
        return from.isBlank() ? getSmtpUsername() : from;
    }

    public String getSmtpFromName() {
        return get("SMTP_FROM_NAME", "RecycleConnect Ethiopia");
    }

    public String getSupportInboxEmail() {
        String inbox = get("SUPPORT_INBOX_EMAIL", "");
        return inbox.isBlank() ? getSmtpFromEmail() : inbox;
    }

    public boolean isSeedDemoData() {
        return "development".equalsIgnoreCase(getAppEnv())
                && Boolean.parseBoolean(get("SEED_DEMO_DATA", "false"));
    }
}
