package com.campus.servlet;

import com.campus.entity.User;
import com.campus.service.CommentService;
import com.campus.service.ServiceResult;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 发布评价 Servlet（控制层）
 * 校验与事务写入交由 CommentService 处理：须有已完成订单且每人每书仅一次。
 */
@WebServlet("/addComment")
public class AddCommentServlet extends HttpServlet {

    private final CommentService commentService = new CommentService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        User loginUser = (User) request.getSession().getAttribute("user");
        int bookId = 0;
        String msg;

        try {
            bookId = Integer.parseInt(request.getParameter("bookId"));
            int score = Integer.parseInt(request.getParameter("score"));
            String content = request.getParameter("content");
            ServiceResult result = commentService.add(bookId, loginUser.getId(), score, content);
            msg = result.getMessage();
        } catch (Exception e) {
            e.printStackTrace();
            msg = "评价失败，参数错误";
        }

        request.getSession().setAttribute("msg", msg);
        if (bookId > 0) {
            response.sendRedirect(request.getContextPath() + "/bookDetail?id=" + bookId);
        } else {
            response.sendRedirect(request.getContextPath() + "/index");
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendRedirect(request.getContextPath() + "/index");
    }
}
