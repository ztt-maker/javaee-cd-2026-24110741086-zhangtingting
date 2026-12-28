package com.campus.servlet;

import com.campus.entity.User;
import com.campus.service.BookService;
import com.campus.service.ServiceResult;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 删除教材 Servlet（控制层）
 * 只能删除自己发布的教材；若该教材已被订单引用，由 BookService 给出提示
 */
@WebServlet("/deleteBook")
public class DeleteBookServlet extends HttpServlet {

    private final BookService bookService = new BookService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            int id = Integer.parseInt(request.getParameter("id"));
            User loginUser = (User) request.getSession().getAttribute("user");
            if (loginUser == null) {
                request.getSession().setAttribute("msg", "请先登录后再操作");
            } else {
                ServiceResult result = bookService.delete(id, loginUser.getId());
                request.getSession().setAttribute("msg", result.getMessage());
            }
        } catch (Exception e) {
            e.printStackTrace();
            request.getSession().setAttribute("msg", "删除失败，参数错误");
        }
        response.sendRedirect(request.getContextPath() + "/myBooks");
    }
}
