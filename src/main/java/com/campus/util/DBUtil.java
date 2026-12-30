package com.campus.util;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * 数据库工具类
 * 1. 启动时读取 db.properties，注册 JDBC 驱动
 * 2. 提供获取连接、关闭资源的方法
 */
public class DBUtil {

    private static String url;
    private static String username;
    private static String password;

    /**
     * 事务上下文：保存当前线程正在使用的事务连接。
     * DAO 通过 getConnection() 取连接、通过 close() 还连接时，
     * 若处于事务中则复用同一连接且不提前关闭，由 Service 层统一提交/回滚。
     */
    private static final ThreadLocal<Connection> TX_CONNECTION = new ThreadLocal<>();

    // 静态代码块：类加载时执行一次，读取配置并加载驱动
    static {
        try (InputStream in = DBUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in == null) {
                throw new RuntimeException("未找到 db.properties 配置文件");
            }
            Properties props = new Properties();
            props.load(in);

            String driver = props.getProperty("driver");
            url = props.getProperty("url");
            username = props.getProperty("username");
            password = props.getProperty("password");

            // 部署加固：环境变量优先于配置文件，换环境时不必重新打包 WAR。
            // 未设置环境变量时保持 db.properties 中的原值，本地开发行为不变。
            url = envOrDefault("DB_URL", url);
            username = envOrDefault("DB_USERNAME", username);
            password = envOrDefault("DB_PASSWORD", password);

            Class.forName(driver); // 注册驱动
        } catch (Exception e) {
            // 配置或驱动有问题时，直接抛出，方便在启动阶段发现问题
            throw new ExceptionInInitializerError("数据库初始化失败：" + e.getMessage());
        }
    }

    /**
     * 读取环境变量，未设置或为空时回退到配置文件中的值
     *
     * @param key          环境变量名，如 DB_URL
     * @param defaultValue db.properties 中的默认值
     */
    private static String envOrDefault(String key, String defaultValue) {
        String value = System.getenv(key);
        return (value == null || value.trim().isEmpty()) ? defaultValue : value.trim();
    }

    /**
     * 获取数据库连接：事务中复用当前线程的连接，否则新建一个自动提交连接
     */
    public static Connection getConnection() throws SQLException {
        Connection tx = TX_CONNECTION.get();
        if (tx != null) {
            return tx;
        }
        return DriverManager.getConnection(url, username, password);
    }

    /**
     * 开启事务：为当前线程创建连接并关闭自动提交。
     * 仅由 Service 层调用，DAO 不直接调用。
     */
    public static Connection beginTransaction() throws SQLException {
        if (TX_CONNECTION.get() != null) {
            throw new SQLException("当前线程已存在事务，禁止嵌套开启");
        }
        Connection conn = DriverManager.getConnection(url, username, password);
        try {
            // 显式声明隔离级别为 READ_COMMITTED：避免依赖数据库默认值，
            // 配合 reduceStock 的条件更新（当前读加行锁）保证防超卖，同时减少间隙锁带来的锁竞争
            conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            conn.setAutoCommit(false);
        } catch (SQLException e) {
            conn.close();
            throw e;
        }
        TX_CONNECTION.set(conn);
        return conn;
    }

    /** 提交事务并释放连接 */
    public static void commit() throws SQLException {
        Connection conn = TX_CONNECTION.get();
        if (conn == null) {
            throw new SQLException("当前线程没有活动事务");
        }
        try {
            conn.commit();
        } finally {
            releaseTransaction();
        }
    }

    /** 回滚事务并释放连接 */
    public static void rollback() {
        Connection conn = TX_CONNECTION.get();
        if (conn == null) {
            return;
        }
        try {
            conn.rollback();
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            releaseTransaction();
        }
    }

    /** 事务回调接口，供 executeInTransaction 使用 */
    @FunctionalInterface
    public interface TransactionWork<T> {
        T run(Connection conn) throws SQLException;
    }

    /**
     * 事务模板方法：开启事务 → 执行业务 → 成功提交 / 异常回滚，保证跨 DAO 操作的原子性。
     * 业务代码在 work 中通过各 DAO 访问数据库（DAO 会自动复用事务连接）。
     */
    public static <T> T executeInTransaction(TransactionWork<T> work) throws SQLException {
        beginTransaction();
        try {
            T result = work.run(TX_CONNECTION.get());
            commit();
            return result;
        } catch (SQLException e) {
            rollback();
            throw e;
        } catch (RuntimeException e) {
            rollback();
            throw e;
        }
    }

    /** 恢复自动提交、关闭连接并清理线程变量 */
    private static void releaseTransaction() {
        Connection conn = TX_CONNECTION.get();
        TX_CONNECTION.remove();
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
            } catch (SQLException ignored) {
            }
            try {
                conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    /** 关闭结果集、语句对象、连接（常用于查询） */
    public static void close(ResultSet rs, Statement stmt, Connection conn) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        close(conn, stmt);
    }

    /**
     * 关闭连接和语句对象（常用于增删改）
     * 事务中的连接由 commit()/rollback() 统一释放，此处只关闭语句对象
     */
    public static void close(Connection conn, Statement stmt) {
        if (stmt != null) {
            try {
                stmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        if (conn != null && conn != TX_CONNECTION.get()) {
            try {
                conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
}
