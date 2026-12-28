package com.campus.servlet;

import com.campus.entity.Book;
import com.campus.service.BookService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 首页 Servlet（控制层）
 * 仅解析请求参数并调用 BookService，查询上架教材列表；带 keyword 时按书名模糊搜索
 */
@WebServlet("/index")
public class IndexServlet extends HttpServlet {

    private final BookService bookService = new BookService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        String keyword = request.getParameter("keyword");
        keyword = keyword == null ? "" : keyword.trim();

        List<Book> books;
        try {
            books = bookService.search(keyword);
        } catch (Exception e) {
            e.printStackTrace();
            books = new ArrayList<>();
            request.setAttribute("error", "教材加载失败，请刷新重试");
        }

        request.setAttribute("books", books);
        request.setAttribute("keyword", keyword);
        request.getRequestDispatcher("/index.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }
}
