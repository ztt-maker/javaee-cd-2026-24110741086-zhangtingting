package com.campus.service;

import com.campus.dao.BookDao;
import com.campus.dao.OrderDao;
import com.campus.entity.Book;
import com.campus.entity.Order;
import com.campus.util.DBUtil;

import java.sql.SQLException;
import java.util.List;

/**
 * 订单业务层：把"扣库存 + 建单""改状态 + 回库存"放在同一事务中执行，
 * 解决原实现跨 DAO 非原子导致的库存与订单不一致问题。
 */
public class OrderService {

    private final BookDao bookDao = new BookDao();
    private final OrderDao orderDao = new OrderDao();

    /**
     * 下单：事务内完成身份/上架/库存校验、条件扣库存与订单创建，
     * 任一步失败即整体回滚，无需手工补偿库存。
     */
    public ServiceResult createOrder(int bookId, int buyerUserId, int quantity) {
        if (quantity < 1) {
            return ServiceResult.fail("购买数量至少为 1");
        }
        try {
            return DBUtil.executeInTransaction(conn -> {
                Book book = bookDao.findById(bookId);
                if (book == null) {
                    return ServiceResult.fail("教材不存在");
                }
                if (book.getStatus() == null || book.getStatus() != 1) {
                    return ServiceResult.fail("该教材已下架，无法下单");
                }
                if (book.getUserId().equals(buyerUserId)) {
                    return ServiceResult.fail("不能购买自己发布的教材");
                }
                if (book.getStock() < quantity) {
                    return ServiceResult.fail("库存不足，当前仅剩 " + book.getStock() + " 本");
                }
                // 条件更新防超卖，影响行数为 0 视为并发下库存已被抢占
                if (!bookDao.reduceStock(bookId, quantity)) {
                    throw new SQLException("库存不足，防止超卖");
                }
                Order order = new Order();
                order.setBookId(bookId);
                order.setBuyerUserId(buyerUserId);
                order.setPrice(book.getPrice());
                order.setQuantity(quantity);
                if (!orderDao.add(order)) {
                    throw new SQLException("订单创建失败");
                }
                return ServiceResult.ok("下单成功，请在“我的订单”中查看");
            });
        } catch (SQLException e) {
            return ServiceResult.fail("下单失败，请稍后重试");
        }
    }

    /**
     * 修改订单状态：仅买家本人且处于 0-待确认 时可操作。
     * status=1 确认完成；status=2 取消并在同一事务内恢复库存。
     */
    public ServiceResult updateStatus(int orderId, int buyerUserId, int status) {
        if (status != 1 && status != 2) {
            return ServiceResult.fail("不支持的订单状态");
        }
        try {
            return DBUtil.executeInTransaction(conn -> {
                Order order = orderDao.findById(orderId);
                if (order == null) {
                    return ServiceResult.fail("订单不存在");
                }
                if (!order.getBuyerUserId().equals(buyerUserId)) {
                    return ServiceResult.fail("无权操作该订单");
                }
                if (order.getStatus() != 0) {
                    return ServiceResult.fail("该订单已处理，不能重复操作");
                }
                // 带预期状态的条件更新，防止并发重复处理
                if (!orderDao.updateStatusFromPending(orderId, status)) {
                    throw new SQLException("订单状态已被其他请求修改");
                }
                if (status == 2 && !bookDao.addStock(order.getBookId(), order.getQuantity())) {
                    throw new SQLException("恢复库存失败");
                }
                return ServiceResult.ok(status == 1
                        ? "交易已完成，现在可以评价教材啦"
                        : "订单已取消，库存已恢复");
            });
        } catch (SQLException e) {
            return ServiceResult.fail("操作失败，请稍后重试");
        }
    }

    public List<Order> findByBuyerId(int buyerUserId) {
        return orderDao.findByBuyerId(buyerUserId);
    }

    public List<Order> findAll() {
        return orderDao.findAll();
    }

    public Order findById(int orderId) {
        return orderDao.findById(orderId);
    }

    public boolean hasFinishedOrder(int buyerUserId, int bookId) {
        return orderDao.hasFinishedOrder(buyerUserId, bookId);
    }
}
