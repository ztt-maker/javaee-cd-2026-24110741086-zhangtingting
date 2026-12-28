package com.campus.servlet;

import com.campus.entity.User;
import com.campus.service.UserService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 管理员 - 用户管理（控制层）
 * GET /admin/user → 查看全部用户
 */
@WebServlet("/admin/user")
public class AdminUserServlet extends HttpServlet {

    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            List<User> users = userService.findAll();
            request.setAttribute("users", users);
        } catch (Exception e) {
            e.printStackTrace();
            request.setAttribute("error", "用户加载失败");
        }
        request.setAttribute("activeTab", "user");
        request.getRequestDispatcher("/adminIndex.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }
}
