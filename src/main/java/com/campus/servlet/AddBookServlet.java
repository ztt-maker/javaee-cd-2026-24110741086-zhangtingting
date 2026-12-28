package com.campus.servlet;

import com.campus.entity.Book;
import com.campus.entity.User;
import com.campus.service.BookService;
import com.campus.service.ServiceResult;
import com.campus.util.UploadUtil;
import org.apache.commons.fileupload.FileUploadBase;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/**
 * 发布教材 Servlet（控制层）
 * GET  /addBook → 打开发布页面
 * POST /addBook → 解析表单与图片，调用 BookService 完成校验与入库
 */
@WebServlet("/addBook")
public class AddBookServlet extends HttpServlet {

    private final BookService bookService = new BookService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/publishBook.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // 1. 解析 multipart 表单（含图片上传），失败时给出具体原因
        Map<String, String> data;
        try {
            data = UploadUtil.parse(request);
        } catch (FileUploadBase.FileSizeLimitExceededException | FileUploadBase.SizeLimitExceededException e) {
            request.setAttribute("error", "图片大小不能超过 5MB，请压缩后重新上传");
            request.getRequestDispatcher("/publishBook.jsp").forward(request, response);
            return;
        } catch (IllegalArgumentException e) {
            request.setAttribute("error", e.getMessage());
            request.getRequestDispatcher("/publishBook.jsp").forward(request, response);
            return;
        } catch (Exception e) {
            e.printStackTrace();
            request.setAttribute("error", "图片上传失败：" + e.getMessage());
            request.getRequestDispatcher("/publishBook.jsp").forward(request, response);
            return;
        }

        // 2. 组装教材对象（价格与库存解析失败回显表单）
        Book book = new Book();
        book.setName(trim(data.get("name")));
        book.setAuthor(trim(data.get("author")));
        book.setPublisher(trim(data.get("publisher")));
        book.setGrade(trim(data.get("grade")));
        book.setSubject(trim(data.get("subject")));
        book.setBookCondition(trim(data.get("bookCondition")));
        book.setDescription(trim(data.get("description")));
        book.setImage(data.get("image"));

        try {
            book.setPrice(Double.parseDouble(trim(data.get("price"))));
            book.setStock(Integer.parseInt(trim(data.get("stock"))));
        } catch (NumberFormatException e) {
            forwardError(request, response, "价格和库存必须填写数字", book);
            return;
        }

        // 3. 发布人取当前登录用户（未登录会被 LoginFilter 拦截）
        User loginUser = (User) request.getSession().getAttribute("user");
        if (loginUser == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }

        // 4. 由 BookService 校验业务规则并入库
        try {
            ServiceResult result = bookService.publish(book, loginUser.getId());
            if (result.isSuccess()) {
                request.getSession().setAttribute("msg", result.getMessage());
                response.sendRedirect(request.getContextPath() + "/myBooks");
            } else {
                forwardError(request, response, result.getMessage(), book);
            }
        } catch (Exception e) {
            e.printStackTrace();
            forwardError(request, response, "发布失败：" + e.getMessage(), book);
        }
    }

    private void forwardError(HttpServletRequest request, HttpServletResponse response,
                              String error, Book book) throws ServletException, IOException {
        request.setAttribute("error", error);
        request.setAttribute("book", book);
        request.getRequestDispatcher("/publishBook.jsp").forward(request, response);
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
