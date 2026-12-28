package com.campus.servlet;

import com.campus.service.ServiceResult;
import com.campus.service.UserService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 注册 Servlet（控制层）
 * GET  /register → 打开注册页
 * POST /register → 参数交由 UserService 校验并加密入库，角色固定为 student
 */
@WebServlet("/register")
public class RegisterServlet extends HttpServlet {

    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/register.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 必须在 getParameter 之前设置编码，否则中文姓名会乱码
        request.setCharacterEncoding("UTF-8");

        String username = trim(request.getParameter("username"));
        String name = trim(request.getParameter("name"));
        String phone = trim(request.getParameter("phone"));
        String password = request.getParameter("password");
        String confirmPassword = request.getParameter("confirmPassword");

        try {
            ServiceResult result = userService.register(username, password, confirmPassword, name, phone);
            if (result.isSuccess()) {
                request.getSession().setAttribute("msg", result.getMessage());
                response.sendRedirect(request.getContextPath() + "/login.jsp");
            } else {
                forwardError(request, response, result.getMessage());
            }
        } catch (Exception e) {
            e.printStackTrace();
            forwardError(request, response, "系统异常：" + e.getMessage());
        }
    }

    /** 校验失败：把错误信息带回注册页 */
    private void forwardError(HttpServletRequest request, HttpServletResponse response, String error)
            throws ServletException, IOException {
        request.setAttribute("error", error);
        request.getRequestDispatcher("/register.jsp").forward(request, response);
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
