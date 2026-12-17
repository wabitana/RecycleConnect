package com.recycleconnect.repositories;

import com.recycleconnect.enums.TransactionStatus;
import com.recycleconnect.models.Transaction;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class TransactionRepository extends BaseRepository {
    private static final String BASE_SELECT = """
            SELECT t.*, m.title AS material_title,
                   owner.full_name AS owner_name,
                   collector.full_name AS collector_name,
                   comp.company_name AS company_name
            FROM transactions t
            JOIN materials m ON t.material_id = m.id
            JOIN users owner ON t.owner_id = owner.id
            JOIN users collector ON t.collector_id = collector.id
            LEFT JOIN companies comp ON t.company_id = comp.id
            """;

    public TransactionRepository(DataSource dataSource) {
        super(dataSource);
    }

    public void create(Connection conn, Transaction tx) throws SQLException {
        String sql = """
                INSERT INTO transactions (
                    request_id, material_id, owner_id, collector_id, company_id,
                    quantity, unit, agreed_price, currency, transaction_status, notes
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, tx.getRequestId());
            ps.setLong(2, tx.getMaterialId());
            ps.setLong(3, tx.getOwnerId());
            ps.setLong(4, tx.getCollectorId());
            setLongOrNull(ps, 5, tx.getCompanyId());
            ps.setBigDecimal(6, tx.getQuantity());
            ps.setString(7, tx.getUnit());
            ps.setBigDecimal(8, tx.getAgreedPrice());
            ps.setString(9, tx.getCurrency());
            ps.setString(10, tx.getTransactionStatus().name());
            ps.setString(11, tx.getNotes());
            ps.executeUpdate();
        }
    }

    public void updateStatusByRequestId(Connection conn, long requestId, TransactionStatus status, String notes) throws SQLException {
        String sql = """
                UPDATE transactions
                SET transaction_status = ?,
                    notes = COALESCE(?, notes),
                    completed_at = CASE WHEN ? = 'COMPLETED' THEN CURRENT_TIMESTAMP ELSE completed_at END,
                    updated_at = CURRENT_TIMESTAMP
                WHERE request_id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, notes);
            ps.setString(3, status.name());
            ps.setLong(4, requestId);
            ps.executeUpdate();
        }
    }

    public List<Transaction> findByUser(long userId) {
        String sql = BASE_SELECT + " WHERE t.owner_id = ? OR t.collector_id = ? ORDER BY t.created_at DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, userId);
            List<Transaction> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to fetch user transactions", ex);
        }
    }

    public List<Transaction> findAll(int page, int pageSize) {
        String sql = BASE_SELECT + " ORDER BY t.created_at DESC LIMIT ? OFFSET ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, pageSize);
            ps.setInt(2, (page - 1) * pageSize);
            List<Transaction> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to fetch all transactions", ex);
        }
    }

    private Transaction mapRow(ResultSet rs) throws SQLException {
        Transaction t = new Transaction();
        t.setId(rs.getLong("id"));
        t.setRequestId(rs.getLong("request_id"));
        t.setMaterialId(rs.getLong("material_id"));
        t.setMaterialTitle(rs.getString("material_title"));
        t.setOwnerId(rs.getLong("owner_id"));
        t.setOwnerName(rs.getString("owner_name"));
        t.setCollectorId(rs.getLong("collector_id"));
        t.setCollectorName(rs.getString("collector_name"));
        t.setCompanyId(getLongOrNull(rs, "company_id"));
        t.setCompanyName(rs.getString("company_name"));
        t.setQuantity(rs.getBigDecimal("quantity"));
        t.setUnit(rs.getString("unit"));
        t.setAgreedPrice(rs.getBigDecimal("agreed_price"));
        t.setCurrency(rs.getString("currency"));
        t.setTransactionStatus(TransactionStatus.valueOf(rs.getString("transaction_status")));
        t.setNotes(rs.getString("notes"));
        t.setCompletedAt(getInstant(rs, "completed_at"));
        t.setCreatedAt(getInstant(rs, "created_at"));
        t.setUpdatedAt(getInstant(rs, "updated_at"));
        return t;
    }
}
