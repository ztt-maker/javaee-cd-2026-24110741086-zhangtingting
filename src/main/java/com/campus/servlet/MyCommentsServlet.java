package com.campus.servlet;

import com.campus.entity.Comment;
import com.campus.entity.User;
import com.campus.service.CommentService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 我的评价 Servlet（控制层）
 * GET /myComments → 从 session 取登录用户，查询该用户发布的全部评价
 */
@WebServlet("/myComments")
public class MyCommentsServlet extends HttpServlet {

    private final CommentService commentService = new CommentService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 登录校验（LoginFilter 已拦一层，这里兜底）
        User loginUser = (User) request.getSession().getAttribute("user");
        if (loginUser == null) {
            request.getSession().setAttribute("msg", "请先登录后再查看我的评价");
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }

        List<Comment> comments = new ArrayList<>();
        try {
            comments = commentService.findByUserId(loginUser.getId());
        } catch (Exception e) {
            e.printStackTrace();
            request.setAttribute("error", "评价加载失败，请刷新重试");
        }

        request.setAttribute("comments", comments);
        request.getRequestDispatcher("/myComments.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }
}
