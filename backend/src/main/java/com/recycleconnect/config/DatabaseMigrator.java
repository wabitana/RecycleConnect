package com.recycleconnect.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.stream.Collectors;

public class DatabaseMigrator {
    private static final Logger log = LoggerFactory.getLogger(DatabaseMigrator.class);

    private record Migration(String version, String description, String resourcePath) {
    }

    private static final List<Migration> MIGRATIONS = List.of(
            new Migration("V1", "Initial RecycleConnect relational schema", "/db/migrations/V1__initial_schema.sql"),
            new Migration("V2", "Seed default roles, categories, and system settings", "/db/migrations/V2__seed_categories_and_settings.sql"),
            new Migration("V3", "Circular ecosystem features (passports, RFQs, manifests, fleet, ESG, rewards)", "/db/migrations/V3__circular_ecosystem_features.sql"),
            new Migration("V4", "Email verification, 2FA, contact messages, and email delivery logs", "/db/migrations/V4__email_verification_2fa_and_contact.sql")
    );

    private final DataSource dataSource;

    public DatabaseMigrator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public void migrate() {
        try (Connection conn = dataSource.getConnection()) {
            boolean isH2 = "H2".equalsIgnoreCase(conn.getMetaData().getDatabaseProductName());
            ensureMigrationsTable(conn, isH2);
            for (Migration migration : MIGRATIONS) {
                if (isApplied(conn, migration.version())) {
                    continue;
                }
                log.info("Applying database migration {}: {}", migration.version(), migration.description());
                String sql = loadResource(migration.resourcePath());
                if (isH2) {
                    sql = adaptPostgresSqlForH2(sql);
                }
                executeMigration(conn, migration, sql);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Database migration failed", ex);
        }
    }

    private void ensureMigrationsTable(Connection conn, boolean isH2) throws SQLException {
        String tsType = isH2 ? "TIMESTAMP WITH TIME ZONE" : "TIMESTAMPTZ";
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS schema_migrations (
                        version VARCHAR(50) PRIMARY KEY,
                        description VARCHAR(255) NOT NULL,
                        applied_at """ + " " + tsType + """
                     NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
        }
    }

    private String adaptPostgresSqlForH2(String sql) {
        return sql
                .replace("TIMESTAMPTZ", "TIMESTAMP WITH TIME ZONE")
                .replaceAll("(?i)ON\\s+CONFLICT\\s*\\([^)]+\\)\\s*DO\\s+NOTHING", "");
    }

    private boolean isApplied(Connection conn, String version) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM schema_migrations WHERE version = ?")) {
            ps.setString(1, version);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void executeMigration(Connection conn, Migration migration, String sql) throws SQLException {
        boolean oldAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            for (String statement : splitSqlStatements(sql)) {
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute(statement);
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO schema_migrations (version, description) VALUES (?, ?)")) {
                ps.setString(1, migration.version());
                ps.setString(2, migration.description());
                ps.executeUpdate();
            }
            conn.commit();
        } catch (SQLException ex) {
            conn.rollback();
            throw ex;
        } finally {
            conn.setAutoCommit(oldAutoCommit);
        }
    }

    private String loadResource(String path) {
        try (InputStream is = DatabaseMigrator.class.getResourceAsStream(path)) {
            if (is == null) {
                throw new IllegalStateException("Migration resource not found: " + path);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                return reader.lines().collect(Collectors.joining("\n"));
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read migration resource: " + path, ex);
        }
    }

    private List<String> splitSqlStatements(String sql) {
        // Strip single-line comments and split on semicolons outside single-quoted literals
        StringBuilder cleaned = new StringBuilder();
        for (String line : sql.split("\r?\n")) {
            String trimmed = line.trim();
            if (!trimmed.startsWith("--")) {
                cleaned.append(line).append('\n');
            }
        }

        List<String> statements = new java.util.ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;
        String text = cleaned.toString();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '\'' && (i == 0 || text.charAt(i - 1) != '\\')) {
                inSingleQuote = !inSingleQuote;
                current.append(ch);
            } else if (ch == ';' && !inSingleQuote) {
                String stmt = current.toString().trim();
                if (!stmt.isEmpty()) {
                    statements.add(stmt);
                }
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        String tail = current.toString().trim();
        if (!tail.isEmpty()) {
            statements.add(tail);
        }
        return statements;
    }
}
