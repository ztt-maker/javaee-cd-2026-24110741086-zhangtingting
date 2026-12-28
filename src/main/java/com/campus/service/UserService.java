package com.campus.service;

import com.campus.dao.UserDao;
import com.campus.entity.User;
import com.campus.util.MD5Util;

import java.sql.SQLException;
import java.util.List;

/**
 * 用户业务层：负责身份校验、注册校验与密码加密，隔离 Servlet 与 DAO。
 */
public class UserService {

    private final UserDao userDao = new UserDao();

    /** 登录：MD5 加密后交由 DAO 比对 */
    public User login(String username, String password) {
        if (username == null || username.trim().isEmpty()
                || password == null || password.trim().isEmpty()) {
            return null;
        }
        return userDao.login(username.trim(), MD5Util.md5(password));
    }

    /**
     * 注册：完成参数校验、用户名查重与密码加密后入库。
     * SQLException 按约束分类转成可读提示，避免把数据库错误暴露到页面。
     */
    public ServiceResult register(String username, String password, String confirmPassword,
                                  String name, String phone) {
        username = username == null ? "" : username.trim();
        name = name == null ? "" : name.trim();
        phone = phone == null ? "" : phone.trim();

        if (username.length() < 3 || username.length() > 20) {
            return ServiceResult.fail("用户名长度须为 3~20 个字符");
        }
        if (password == null || password.length() < 6) {
            return ServiceResult.fail("密码长度不能少于 6 位");
        }
        if (!password.equals(confirmPassword)) {
            return ServiceResult.fail("两次输入的密码不一致");
        }
        if (name.isEmpty()) {
            return ServiceResult.fail("姓名不能为空");
        }
        if (!phone.isEmpty() && !phone.matches("\\d{11}")) {
            return ServiceResult.fail("手机号须为 11 位数字");
        }
        if (userDao.findByUsername(username) != null) {
            return ServiceResult.fail("用户名已存在，请更换");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(MD5Util.md5(password)); // 密码加密存储，不落明文
        user.setName(name);
        user.setPhone(phone.isEmpty() ? null : phone);
        user.setRole("student"); // 注册角色固定为学生，管理员仅由脚本预置

        try {
            return userDao.add(user)
                    ? ServiceResult.ok("注册成功，请登录")
                    : ServiceResult.fail("注册失败，请稍后重试");
        } catch (SQLException e) {
            String info = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
            if (info.contains("duplicate entry")) {
                return ServiceResult.fail("用户名已存在，请更换");
            }
            if (info.contains("access denied") || info.contains("unknown database") || info.contains("doesn't exist")) {
                return ServiceResult.fail("数据库连接或初始化异常，请联系管理员");
            }
            return ServiceResult.fail("注册失败：" + e.getMessage());
        }
    }

    public List<User> findAll() {
        return userDao.findAll();
    }

    public User findById(int id) {
        return userDao.findById(id);
    }

    public User findByUsername(String username) {
        return userDao.findByUsername(username);
    }
}
