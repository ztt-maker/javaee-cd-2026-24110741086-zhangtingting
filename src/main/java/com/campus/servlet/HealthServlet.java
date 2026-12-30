package com.campus.servlet;

import com.campus.util.DBUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 部署健康检查端点 GET /health
 * 用途：部署后用 curl 或监控脚本判断“应用起来了没有、数据库连没连上”，
 * 不需要登录，也不依赖任何 JSP 渲染，因此可以用于自动化验证脚本。
 * <p>
 * 返回示例（正常）：
 * {"status":"UP","db":"UP","contextPath":"/campus-book-trade","serverTime":"2026-11-27 10:00:00",
 *  "dbCheckMs":3,"jvmMemoryMb":128,"jvmFreeMb":64,"javaVersion":"1.8.0_504","uptimeMs":3600000}
 * 数据库异常时 HTTP 状态码为 503，status/db 均为 DOWN，并附 dbError。
 * 在原字段基础上增加系统监控指标，便于部署后健康检查与运行观测。
 */
@WebServlet("/health")
public class HealthServlet extends HttpServlet {

    /** 服务启动时间，用于计算运行时长 */
    private static final long START_TIME = System.currentTimeMillis();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");

        boolean dbUp = false;
        String dbError = "";
        long dbCheckMs = -1;
        Connection conn = null;
        long t0 = System.currentTimeMillis();
        try {
            conn = DBUtil.getConnection();
            dbUp = conn != null && !conn.isClosed();
            dbCheckMs = System.currentTimeMillis() - t0;
        } catch (Exception e) {
            dbError = e.getClass().getSimpleName();
            dbCheckMs = System.currentTimeMillis() - t0;
        } finally {
            DBUtil.close(conn, null);
        }

        String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        String contextPath = request.getContextPath();
        Runtime runtime = Runtime.getRuntime();
        long jvmMemoryMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
        long jvmFreeMb = runtime.freeMemory() / (1024 * 1024);
        String javaVersion = System.getProperty("java.version", "unknown");
        long uptimeMs = System.currentTimeMillis() - START_TIME;

        StringBuilder json = new StringBuilder();
        json.append("{\"status\":\"").append(dbUp ? "UP" : "DOWN").append("\",")
                .append("\"db\":\"").append(dbUp ? "UP" : "DOWN").append("\",")
                .append("\"contextPath\":\"").append(contextPath).append("\",")
                .append("\"serverTime\":\"").append(time).append("\",")
                .append("\"dbCheckMs\":").append(dbCheckMs).append(",")
                .append("\"jvmMemoryMb\":").append(jvmMemoryMb).append(",")
                .append("\"jvmFreeMb\":").append(jvmFreeMb).append(",")
                .append("\"javaVersion\":\"").append(javaVersion).append("\",")
                .append("\"uptimeMs\":").append(uptimeMs);
        if (!dbUp && !dbError.isEmpty()) {
            json.append(",\"dbError\":\"").append(dbError).append("\"");
        }
        json.append("}");

        response.setStatus(dbUp ? HttpServletResponse.SC_OK : HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        PrintWriter out = response.getWriter();
        out.write(json.toString());
        out.flush();
    }
}
