package com.campus.servlet;

import com.campus.entity.Book;
import com.campus.entity.Comment;
import com.campus.entity.User;
import com.campus.service.BookService;
import com.campus.service.CommentService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 教材详情 Servlet（控制层）
 * 未登录也可以浏览；页面下方展示该教材的全部评价与均分；
 * 生成一次性下单令牌防止重复提交，并判断当前用户能否评价。
 */
@WebServlet("/bookDetail")
public class BookDetailServlet extends HttpServlet {

    private final BookService bookService = new BookService();
    private final CommentService commentService = new CommentService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            int id = Integer.parseInt(request.getParameter("id"));
            Book book = bookService.findById(id);

            if (book == null) {
                request.getSession().setAttribute("msg", "教材不存在或已被删除");
                response.sendRedirect(request.getContextPath() + "/index");
                return;
            }

            List<Comment> comments = new ArrayList<>();
            double avgScore = 0;
            try {
                comments = commentService.findByBookId(id);
                avgScore = commentService.averageScore(comments);
            } catch (Exception e) {
                e.printStackTrace(); // 评价查询失败不影响教材展示
            }

            User loginUser = (User) request.getSession().getAttribute("user");
            // 只要存在已完成订单就展示评价表单，重复评价由 CommentService.add 与唯一索引拦截并提示，
            // 便于演示"每人每书仅评一次"的服务端校验；canComment 保留表示"尚未评价"
            boolean hasFinishedOrder = loginUser != null && commentService.hasFinishedOrder(loginUser.getId(), id);
            boolean canComment = loginUser != null && commentService.canComment(loginUser.getId(), id);

            // 为下单表单下发一次性令牌，与 CreateOrderServlet 配合防止重复提交
            String orderToken = UUID.randomUUID().toString();
            request.getSession().setAttribute("orderToken", orderToken);
            request.setAttribute("orderToken", orderToken);

            request.setAttribute("book", book);
            request.setAttribute("comments", comments);
            request.setAttribute("avgScore", avgScore);
            request.setAttribute("canComment", canComment);
            request.setAttribute("hasFinishedOrder", hasFinishedOrder);
            request.getRequestDispatcher("/bookDetail.jsp").forward(request, response);
        } catch (Exception e) {
            e.printStackTrace();
            request.getSession().setAttribute("msg", "参数错误，教材不存在");
            response.sendRedirect(request.getContextPath() + "/index");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }
}
