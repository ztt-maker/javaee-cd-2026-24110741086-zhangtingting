package com.campus.service;

import com.campus.dao.BookDao;
import com.campus.dao.OrderDao;
import com.campus.entity.Book;

import java.util.List;

/**
 * 教材业务层：封装教材查询、发布、编辑、删除与上下架的业务规则。
 */
public class BookService {

    private final BookDao bookDao = new BookDao();
    private final OrderDao orderDao = new OrderDao();

    public List<Book> findAll() {
        return bookDao.findAll();
    }

    public List<Book> findAllForAdmin() {
        return bookDao.findAllForAdmin();
    }

    public List<Book> search(String keyword) {
        String kw = keyword == null ? "" : keyword.trim();
        return kw.isEmpty() ? findAll() : bookDao.search(kw);
    }

    public List<Book> findByUserId(int userId) {
        return bookDao.findByUserId(userId);
    }

    public Book findById(int id) {
        return bookDao.findById(id);
    }

    /** 发布教材：校验名称、价格、库存，发布人与上架状态由服务端决定 */
    public ServiceResult publish(Book book, int sellerId) {
        if (book == null || book.getName() == null || book.getName().trim().isEmpty()) {
            return ServiceResult.fail("教材名称不能为空");
        }
        if (book.getPrice() == null || book.getPrice() <= 0) {
            return ServiceResult.fail("价格必须大于 0");
        }
        if (book.getStock() == null || book.getStock() < 1) {
            return ServiceResult.fail("库存至少为 1");
        }
        book.setName(book.getName().trim());
        book.setUserId(sellerId); // 忽略客户端传入的发布人，防止伪造身份
        return bookDao.add(book)
                ? ServiceResult.ok("教材发布成功")
                : ServiceResult.fail("教材发布失败，请稍后重试");
    }

    /** 编辑教材：仅发布者本人可操作，且不允许修改上下架状态 */
    public ServiceResult update(Book book, int loginUserId) {
        Book old = bookDao.findById(book.getId());
        if (old == null) {
            return ServiceResult.fail("教材不存在");
        }
        if (!old.getUserId().equals(loginUserId)) {
            return ServiceResult.fail("无权修改他人发布的教材");
        }
        if (book.getName() == null || book.getName().trim().isEmpty()) {
            return ServiceResult.fail("教材名称不能为空");
        }
        if (book.getPrice() == null || book.getPrice() <= 0) {
            return ServiceResult.fail("价格必须大于 0");
        }
        if (book.getStock() == null || book.getStock() < 1) {
            return ServiceResult.fail("库存至少为 1");
        }
        book.setName(book.getName().trim());
        book.setUserId(old.getUserId());
        return bookDao.update(book)
                ? ServiceResult.ok("教材修改成功")
                : ServiceResult.fail("教材修改失败，请稍后重试");
    }

    /** 删除教材：校验归属，被订单外键引用时给出明确提示 */
    public ServiceResult delete(int bookId, int loginUserId) {
        Book old = bookDao.findById(bookId);
        if (old == null) {
            return ServiceResult.fail("教材不存在");
        }
        if (!old.getUserId().equals(loginUserId)) {
            return ServiceResult.fail("无权删除他人发布的教材");
        }
        return bookDao.delete(bookId)
                ? ServiceResult.ok("教材已删除")
                : ServiceResult.fail("该教材已被订单引用，不能删除");
    }

    /** 管理员上下架：下架前检查是否存在待确认订单，避免正在交易的教材被下架 */
    public ServiceResult updateStatus(int bookId, int status) {
        if (status != 0 && status != 1) {
            return ServiceResult.fail("不支持的教材状态");
        }
        if (status == 0 && orderDao.hasPendingOrder(bookId)) {
            return ServiceResult.fail("该教材存在未完成订单，不能下架");
        }
        return bookDao.updateStatus(bookId, status)
                ? ServiceResult.ok(status == 1 ? "教材已上架" : "教材已下架")
                : ServiceResult.fail("操作失败，教材不存在");
    }
}
