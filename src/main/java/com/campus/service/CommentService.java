package com.campus.service;

import com.campus.dao.CommentDao;
import com.campus.dao.OrderDao;
import com.campus.entity.Comment;
import com.campus.util.DBUtil;

import java.sql.SQLException;
import java.util.List;

/**
 * 评价业务层：校验评分、内容、已完成订单与唯一性，
 * 并在事务内写入评价；数据库唯一索引兜底防止并发重复评价。
 */
public class CommentService {

    private final CommentDao commentDao = new CommentDao();
    private final OrderDao orderDao = new OrderDao();

    /** 发布评价：返回面向用户的校验或写入结果 */
    public ServiceResult add(int bookId, int userId, int score, String rawContent) {
        final String content = rawContent == null ? "" : rawContent.trim();
        if (score < 1 || score > 5) {
            return ServiceResult.fail("评分必须在 1~5 星之间");
        }
        if (content.isEmpty()) {
            return ServiceResult.fail("评价内容不能为空");
        }
        if (content.length() > 500) {
            return ServiceResult.fail("评价内容不能超过 500 字");
        }
        try {
            return DBUtil.executeInTransaction(conn -> {
                if (!orderDao.hasFinishedOrder(userId, bookId)) {
                    return ServiceResult.fail("只有完成交易的教材才能评价");
                }
                if (commentDao.existsByUserAndBook(userId, bookId)) {
                    return ServiceResult.fail("你已经评价过这本教材了");
                }
                Comment comment = new Comment();
                comment.setBookId(bookId);
                comment.setUserId(userId);
                comment.setScore(score);
                comment.setContent(content);
                try {
                    if (!commentDao.addStrict(comment)) {
                        throw new SQLException("评价写入失败");
                    }
                } catch (SQLException e) {
                    String info = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
                    if (info.contains("duplicate") || info.contains("uk_user_book")) {
                        return ServiceResult.fail("你已经评价过这本教材了");
                    }
                    throw e;
                }
                return ServiceResult.ok("评价成功，感谢你的反馈");
            });
        } catch (SQLException e) {
            return ServiceResult.fail("评价失败，请稍后重试");
        }
    }

    /** 判断用户当前是否可以评价该教材 */
    public boolean canComment(int userId, int bookId) {
        return hasFinishedOrder(userId, bookId)
                && !commentDao.existsByUserAndBook(userId, bookId);
    }

    /** 判断用户是否拥有该教材的已完成订单（控制评价表单是否展示） */
    public boolean hasFinishedOrder(int userId, int bookId) {
        return orderDao.hasFinishedOrder(userId, bookId);
    }

    public List<Comment> findByBookId(int bookId) {
        return commentDao.findByBookId(bookId);
    }

    public List<Comment> findByUserId(int userId) {
        return commentDao.findByUserId(userId);
    }

    /** 计算评价平均分，保留一位小数 */
    public double averageScore(List<Comment> comments) {
        if (comments == null || comments.isEmpty()) {
            return 0;
        }
        int sum = 0;
        for (Comment c : comments) {
            sum += c.getScore();
        }
        return Math.round(((double) sum / comments.size()) * 10) / 10.0;
    }
}
