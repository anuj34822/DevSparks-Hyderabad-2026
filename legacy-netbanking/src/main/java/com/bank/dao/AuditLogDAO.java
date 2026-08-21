package com.bank.dao;

import com.bank.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * DAO for AUDIT_LOG table (Issue #6).
 */
public class AuditLogDAO {

    private static final Logger LOG = Logger.getLogger(AuditLogDAO.class.getName());

    /**
     * Writes a new audit entry. Silently ignores failures so that an audit write
     * never breaks the main business flow.
     */
    public void log(String eventType, Integer userId, String description, String ipAddress) {
        Connection conn = null; PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(
                    "INSERT INTO AUDIT_LOG (event_type, user_id, description, ip_address) VALUES (?, ?, ?, ?)");
            stmt.setString(1, eventType);
            if (userId != null) stmt.setInt(2, userId); else stmt.setNull(2, java.sql.Types.INTEGER);
            stmt.setString(3, description);
            stmt.setString(4, ipAddress);
            stmt.executeUpdate();
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to write audit log entry: " + eventType, e);
        } finally {
            if (stmt != null) try { stmt.close(); } catch (SQLException e) {}
            DBUtil.closeQuietly(conn);
        }
    }

    /**
     * Returns the most recent {@code limit} audit entries, newest first.
     */
    public List<AuditLog> findRecent(int limit) throws SQLException {
        Connection conn = null; PreparedStatement stmt = null; ResultSet rs = null;
        List<AuditLog> list = new ArrayList<AuditLog>();
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(
                    "SELECT id, event_type, user_id, description, ip_address, timestamp " +
                    "FROM AUDIT_LOG ORDER BY timestamp DESC LIMIT ?");
            stmt.setInt(1, limit);
            rs = stmt.executeQuery();
            while (rs.next()) {
                AuditLog entry = new AuditLog();
                entry.setId(rs.getInt("id"));
                entry.setEventType(rs.getString("event_type"));
                int uid = rs.getInt("user_id");
                if (!rs.wasNull()) entry.setUserId(uid);
                entry.setDescription(rs.getString("description"));
                entry.setIpAddress(rs.getString("ip_address"));
                entry.setTimestamp(rs.getTimestamp("timestamp"));
                list.add(entry);
            }
            return list;
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException e) {}
            if (stmt != null) try { stmt.close(); } catch (SQLException e) {}
            DBUtil.closeQuietly(conn);
        }
    }
}
