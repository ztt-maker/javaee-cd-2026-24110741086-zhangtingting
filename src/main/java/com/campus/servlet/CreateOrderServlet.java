package com.campus.servlet;

import com.campus.entity.User;
import com.campus.service.OrderService;
import com.campus.service.ServiceResult;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * 下单 Servlet（控制层）
 * POST /createOrder → 校验一次性令牌防重复提交，再由 OrderService 在事务内完成下单。
 * 未登录用户会被 LoginFilter 拦截。
 */
@WebServlet("/createOrder")
public class CreateOrderServlet extends HttpServlet {

    private final OrderService orderService = new OrderService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        User loginUser = (User) request.getSession().getAttribute("user");
        int bookId;
        int quantity = 1;

        try {
            bookId = Integer.parseInt(request.getParameter("bookId"));
            String q = request.getParameter("quantity");
            if (q != null && !q.trim().isEmpty()) {
                quantity = Integer.parseInt(q.trim());
            }
        } catch (NumberFormatException e) {
            request.getSession().setAttribute("msg", "参数错误，请重新下单");
            response.sendRedirect(request.getContextPath() + "/index");
            return;
        }

        // 防重复提交：详情页下发一次性令牌，提交后立即消费，刷新或重放会被拒绝
        HttpSession session = request.getSession();
        String token = request.getParameter("orderToken");
        Object expected = session.getAttribute("orderToken");
        if (expected == null || !expected.equals(token)) {
            session.setAttribute("msg", "请勿重复提交订单，请返回详情页重新下单");
            redirectDetail(response, request, bookId);
            return;
        }
        session.removeAttribute("orderToken");

        try {
            ServiceResult result = orderService.createOrder(bookId, loginUser.getId(), quantity);
            session.setAttribute("msg", result.getMessage());
            if (result.isSuccess()) {
                response.sendRedirect(request.getContextPath() + "/myOrders");
            } else {
                redirectDetail(response, request, bookId);
            }
        } catch (Exception e) {
            e.printStackTrace();
            session.setAttribute("msg", "下单失败，请稍后重试");
            redirectDetail(response, request, bookId);
        }
    }

    private void redirectDetail(HttpServletResponse response, HttpServletRequest request, int bookId)
            throws IOException {
        response.sendRedirect(request.getContextPath() + "/bookDetail?id=" + bookId);
    }
}
