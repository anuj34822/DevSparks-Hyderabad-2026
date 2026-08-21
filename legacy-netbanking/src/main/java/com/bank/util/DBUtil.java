package com.bank.util;

import org.apache.commons.dbcp2.BasicDataSource;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Database connection utility backed by a DBCP2 connection pool (Issue #3).
 *
 * Replaces the previous per-request DriverManager.getConnection() pattern.
 * All DAO callers continue to use getConnection() / closeQuietly() unchanged.
 */
public class DBUtil {

    private static final BasicDataSource DATA_SOURCE;

    static {
        DATA_SOURCE = new BasicDataSource();
        DATA_SOURCE.setDriverClassName("org.sqlite.JDBC");
        DATA_SOURCE.setUrl("jdbc:sqlite:" + getDbPath());

        // Pool sizing
        DATA_SOURCE.setInitialSize(2);
        DATA_SOURCE.setMinIdle(2);
        DATA_SOURCE.setMaxTotal(10);
        DATA_SOURCE.setMaxWaitMillis(5000);

        // Validation
        DATA_SOURCE.setTestOnBorrow(true);
        DATA_SOURCE.setValidationQuery("SELECT 1");
    }

    private static String getDbPath() {
        String custom = System.getProperty("netbanking.db.path");
        if (custom != null) return custom;
        String base = System.getProperty("user.dir");
        File dataDir = new File(base, "data");
        dataDir.mkdirs();
        return new File(dataDir, "netbanking.db").getAbsolutePath();
    }

    /**
     * Borrows a connection from the pool.
     */
    public static Connection getConnection() throws SQLException {
        return DATA_SOURCE.getConnection();
    }

    /**
     * Returns a connection to the pool (or closes it on error).
     */
    public static void closeQuietly(Connection conn) {
        if (conn != null) {
            try { conn.close(); } catch (SQLException e) { /* swallow */ }
        }
    }
}
