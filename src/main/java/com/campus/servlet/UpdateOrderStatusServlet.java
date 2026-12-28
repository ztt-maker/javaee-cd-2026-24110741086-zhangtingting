package com.campus.servlet;

import com.campus.entity.User;
import com.campus.service.OrderService;
import com.campus.service.ServiceResult;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 修改订单状态 Servlet（控制层）
 * 仅买家本人、且订单处于 0-待确认 时才能操作：
 *   status=1 确认完成；status=2 取消订单（在同一事务内恢复库存）
 */
@WebServlet("/updateOrderStatus")
public class UpdateOrderStatusServlet extends HttpServlet {

    private final OrderService orderService = new OrderService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String msg;
        try {
            int orderId = Integer.parseInt(request.getParameter("orderId"));
            int status = Integer.parseInt(request.getParameter("status"));
            User loginUser = (User) request.getSession().getAttribute("user");
            ServiceResult result = orderService.updateStatus(orderId, loginUser.getId(), status);
            msg = result.getMessage();
        } catch (Exception e) {
            e.printStackTrace();
            msg = "操作失败，参数错误";
        }

        request.getSession().setAttribute("msg", msg);
        response.sendRedirect(request.getContextPath() + "/myOrders");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }
}
