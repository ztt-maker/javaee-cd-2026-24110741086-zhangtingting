package com.campus.servlet;

import com.campus.entity.Book;
import com.campus.entity.User;
import com.campus.service.BookService;
import com.campus.service.ServiceResult;
import com.campus.util.UploadUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/**
 * 编辑教材 Servlet（控制层）
 * GET  /editBook?id=1 → 查询教材并打开编辑页（只能编辑自己发布的）
 * POST /editBook      → 保存修改；未重新选择图片时保留原图
 */
@WebServlet("/editBook")
public class EditBookServlet extends HttpServlet {

    private final BookService bookService = new BookService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            int id = Integer.parseInt(request.getParameter("id"));
            User loginUser = (User) request.getSession().getAttribute("user");
            Book book = bookService.findById(id);

            if (book == null || loginUser == null || !book.getUserId().equals(loginUser.getId())) {
                request.getSession().setAttribute("msg", "教材不存在或无权编辑");
                response.sendRedirect(request.getContextPath() + "/myBooks");
                return;
            }
            request.setAttribute("book", book);
            request.getRequestDispatcher("/publishBook.jsp").forward(request, response);
        } catch (Exception e) {
            e.printStackTrace();
            request.getSession().setAttribute("msg", "参数错误，无法编辑");
            response.sendRedirect(request.getContextPath() + "/myBooks");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            Map<String, String> data = UploadUtil.parse(request);
            int id = Integer.parseInt(trim(data.get("id")));

            User loginUser = (User) request.getSession().getAttribute("user");
            Book old = bookService.findById(id);
            if (old == null || loginUser == null || !old.getUserId().equals(loginUser.getId())) {
                request.getSession().setAttribute("msg", "教材不存在或无权编辑");
                response.sendRedirect(request.getContextPath() + "/myBooks");
                return;
            }

            Book book = new Book();
            book.setId(id);
            book.setName(trim(data.get("name")));
            book.setAuthor(trim(data.get("author")));
            book.setPublisher(trim(data.get("publisher")));
            book.setGrade(trim(data.get("grade")));
            book.setSubject(trim(data.get("subject")));
            book.setBookCondition(trim(data.get("bookCondition")));
            book.setDescription(trim(data.get("description")));

            try {
                book.setPrice(Double.parseDouble(trim(data.get("price"))));
                book.setStock(Integer.parseInt(trim(data.get("stock"))));
            } catch (NumberFormatException e) {
                forwardError(request, response, "价格和库存必须填写数字", book);
                return;
            }

            // 没有上传新图片时使用原图
            String image = data.get("image");
            book.setImage(image == null || image.trim().isEmpty() ? old.getImage() : image);

            ServiceResult result = bookService.update(book, loginUser.getId());
            if (!result.isSuccess()) {
                forwardError(request, response, result.getMessage(), book);
                return;
            }
            request.getSession().setAttribute("msg", result.getMessage());
            response.sendRedirect(request.getContextPath() + "/myBooks");
        } catch (Exception e) {
            e.printStackTrace();
            request.getSession().setAttribute("msg", "修改失败：图片格式不支持或文件超过 5MB");
            response.sendRedirect(request.getContextPath() + "/myBooks");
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
