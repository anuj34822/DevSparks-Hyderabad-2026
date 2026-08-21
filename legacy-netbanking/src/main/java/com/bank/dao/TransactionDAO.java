package com.bank.dao;

import com.bank.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Legacy DAO - inline SQL for transactions.
 */
public class TransactionDAO {

    public void create(int fromAccountId, int toAccountId, java.math.BigDecimal amount, String description)
            throws SQLException {
        Connection conn = null; PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement("INSERT INTO TRANSACTIONS (from_account, to_account, amount, description) VALUES (?, ?, ?, ?)");
            stmt.setInt(1, fromAccountId); stmt.setInt(2, toAccountId);
            stmt.setBigDecimal(3, amount); stmt.setString(4, description);
            stmt.executeUpdate();
        } finally {
            if (stmt != null) try { stmt.close(); } catch (SQLException e) {}
            DBUtil.closeQuietly(conn);
        }
    }

    /**
     * Overload that shares a caller-managed connection for atomic transactions (Issue #9).
     * Does NOT close the connection.
     */
    public void create(Connection conn, int fromAccountId, int toAccountId,
                       java.math.BigDecimal amount, String description) throws SQLException {
        PreparedStatement stmt = null;
        try {
            stmt = conn.prepareStatement("INSERT INTO TRANSACTIONS (from_account, to_account, amount, description) VALUES (?, ?, ?, ?)");
            stmt.setInt(1, fromAccountId); stmt.setInt(2, toAccountId);
            stmt.setBigDecimal(3, amount); stmt.setString(4, description);
            stmt.executeUpdate();
        } finally {
            if (stmt != null) try { stmt.close(); } catch (SQLException e) {}
        }
    }

    public List<Transaction> findByAccountId(int accountId) throws SQLException {
        Connection conn = null; PreparedStatement stmt = null; ResultSet rs = null;
        List<Transaction> list = new ArrayList<Transaction>();
        try {
            conn = DBUtil.getConnection();
            String sql = "SELECT t.id, t.from_account, t.to_account, t.amount, t.description, t.timestamp, " +
                    "fa.account_number as from_acct_num, ta.account_number as to_acct_num " +
                    "FROM TRANSACTIONS t " +
                    "LEFT JOIN ACCOUNTS fa ON t.from_account = fa.id " +
                    "LEFT JOIN ACCOUNTS ta ON t.to_account = ta.id " +
                    "WHERE t.from_account = ? OR t.to_account = ? " +
                    "ORDER BY t.timestamp DESC";
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, accountId); stmt.setInt(2, accountId);
            rs = stmt.executeQuery();
            while (rs.next()) {
                Transaction tx = new Transaction();
                tx.setId(rs.getInt("id")); tx.setFromAccountId(rs.getInt("from_account"));
                tx.setToAccountId(rs.getInt("to_account")); tx.setAmount(rs.getBigDecimal("amount"));
                tx.setDescription(rs.getString("description")); tx.setTimestamp(rs.getTimestamp("timestamp"));
                tx.setFromAccountNumber(rs.getString("from_acct_num")); tx.setToAccountNumber(rs.getString("to_acct_num"));
                list.add(tx);
            }
            return list;
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException e) {}
            if (stmt != null) try { stmt.close(); } catch (SQLException e) {}
            DBUtil.closeQuietly(conn);
        }
    }

    /**
     * Paginated variant — returns up to {@code limit} rows starting at {@code offset}.
     */
    public List<Transaction> findByAccountId(int accountId, int offset, int limit) throws SQLException {
        Connection conn = null; PreparedStatement stmt = null; ResultSet rs = null;
        List<Transaction> list = new ArrayList<Transaction>();
        try {
            conn = DBUtil.getConnection();
            String sql = "SELECT t.id, t.from_account, t.to_account, t.amount, t.description, t.timestamp, " +
                    "fa.account_number as from_acct_num, ta.account_number as to_acct_num " +
                    "FROM TRANSACTIONS t " +
                    "LEFT JOIN ACCOUNTS fa ON t.from_account = fa.id " +
                    "LEFT JOIN ACCOUNTS ta ON t.to_account = ta.id " +
                    "WHERE t.from_account = ? OR t.to_account = ? " +
                    "ORDER BY t.timestamp DESC LIMIT ? OFFSET ?";
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, accountId); stmt.setInt(2, accountId);
            stmt.setInt(3, limit); stmt.setInt(4, offset);
            rs = stmt.executeQuery();
            while (rs.next()) {
                Transaction tx = new Transaction();
                tx.setId(rs.getInt("id")); tx.setFromAccountId(rs.getInt("from_account"));
                tx.setToAccountId(rs.getInt("to_account")); tx.setAmount(rs.getBigDecimal("amount"));
                tx.setDescription(rs.getString("description")); tx.setTimestamp(rs.getTimestamp("timestamp"));
                tx.setFromAccountNumber(rs.getString("from_acct_num")); tx.setToAccountNumber(rs.getString("to_acct_num"));
                list.add(tx);
            }
            return list;
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException e) {}
            if (stmt != null) try { stmt.close(); } catch (SQLException e) {}
            DBUtil.closeQuietly(conn);
        }
    }

    /**
     * Counts transactions created in the last {@code days} days (Issue #5).
     */
    public int countRecent(int days) throws SQLException {
        Connection conn = null; PreparedStatement stmt = null; ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(
                    "SELECT COUNT(*) FROM TRANSACTIONS WHERE timestamp >= datetime('now', ? || ' days')");
            stmt.setString(1, "-" + days);
            rs = stmt.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException e) {}
            if (stmt != null) try { stmt.close(); } catch (SQLException e) {}
            DBUtil.closeQuietly(conn);
        }
    }

    /**
     * Sums transfer amounts in the last {@code days} days (Issue #5).
     */
    public java.math.BigDecimal volumeRecent(int days) throws SQLException {
        Connection conn = null; PreparedStatement stmt = null; ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(
                    "SELECT COALESCE(SUM(amount), 0) FROM TRANSACTIONS WHERE timestamp >= datetime('now', ? || ' days')");
            stmt.setString(1, "-" + days);
            rs = stmt.executeQuery();
            return rs.next() ? rs.getBigDecimal(1) : java.math.BigDecimal.ZERO;
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException e) {}
            if (stmt != null) try { stmt.close(); } catch (SQLException e) {}
            DBUtil.closeQuietly(conn);
        }
    }

    /**
     * Returns a list of (date_str, daily_total) for the last {@code days} days (Issue #5).
     * Each entry is a String[2]: index 0 = date label (YYYY-MM-DD), index 1 = total amount.
     */
    public java.util.List<String[]> dailyVolume(int days) throws SQLException {
        Connection conn = null; PreparedStatement stmt = null; ResultSet rs = null;
        java.util.List<String[]> list = new java.util.ArrayList<String[]>();
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(
                    "SELECT date(timestamp) as day, COALESCE(SUM(amount), 0) as total " +
                    "FROM TRANSACTIONS " +
                    "WHERE timestamp >= datetime('now', ? || ' days') " +
                    "GROUP BY day ORDER BY day ASC");
            stmt.setString(1, "-" + days);
            rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new String[]{rs.getString("day"), rs.getString("total")});
            }
            return list;
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException e) {}
            if (stmt != null) try { stmt.close(); } catch (SQLException e) {}
            DBUtil.closeQuietly(conn);
        }
    }

    /**
     * Returns the total number of transactions involving the given account (for pagination).
     */
    public int countByAccountId(int accountId) throws SQLException {
        Connection conn = null; PreparedStatement stmt = null; ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(
                    "SELECT COUNT(*) FROM TRANSACTIONS WHERE from_account = ? OR to_account = ?");
            stmt.setInt(1, accountId); stmt.setInt(2, accountId);
            rs = stmt.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException e) {}
            if (stmt != null) try { stmt.close(); } catch (SQLException e) {}
            DBUtil.closeQuietly(conn);
        }
    }
}
