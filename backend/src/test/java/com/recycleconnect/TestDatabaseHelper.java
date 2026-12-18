package com.recycleconnect;

import com.recycleconnect.config.AppConfig;
import com.recycleconnect.config.DatabaseMigrator;
import com.recycleconnect.config.ServiceRegistry;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

public final class TestDatabaseHelper {
    private TestDatabaseHelper() {
    }

    public static ServiceRegistry createTestRegistry() throws IOException {
        String dbName = "rc_test_" + UUID.randomUUID().toString().replace("-", "");
        Path tempUploadDir = Files.createTempDirectory("rc-test-uploads-");

        System.setProperty("APP_ENV", "test");
        System.setProperty("SMTP_ENABLED", "false");
        System.setProperty("UPLOAD_DIRECTORY", tempUploadDir.toString());
        System.setProperty("DB_URL", "jdbc:h2:mem:" + dbName + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1");

        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(System.getProperty("DB_URL"));
        hc.setUsername("sa");
        hc.setPassword("");
        hc.setMaximumPoolSize(8);
        HikariDataSource ds = new HikariDataSource(hc);

        new DatabaseMigrator(ds).migrate();
        return new ServiceRegistry(new AppConfig(), ds);
    }
}
