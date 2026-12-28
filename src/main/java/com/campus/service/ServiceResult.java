package com.campus.service;

/**
 * 业务层统一返回结果：携带成功标志与面向用户的提示信息，
 * 使 Servlet 只负责解析请求与选择视图，不承载业务判断。
 */
public class ServiceResult {

    private final boolean success;
    private final String message;

    private ServiceResult(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public static ServiceResult ok(String message) {
        return new ServiceResult(true, message);
    }

    public static ServiceResult fail(String message) {
        return new ServiceResult(false, message);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }
}
