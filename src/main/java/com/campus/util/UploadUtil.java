package com.campus.util;

import org.apache.commons.fileupload.FileItem;
import org.apache.commons.fileupload.disk.DiskFileItemFactory;
import org.apache.commons.fileupload.servlet.ServletFileUpload;

import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 文件上传工具类
 * 使用 commons-fileupload 解析 multipart 表单：
 * 1. 普通字段原样放入 Map
 * 2. 图片保存到项目 images 目录，Map 中保存“images/xxx.jpg”这样的相对路径
 */
public class UploadUtil {

    /** 图片保存目录（相对于 Web 应用根目录，即 webapp/images） */
    public static final String IMAGE_DIR = "images";

    /** 允许的图片后缀 */
    private static final String ALLOWED_EXT = "jpg|jpeg|png|gif|bmp|webp";

    /** 单个图片大小上限：5MB */
    private static final long MAX_SIZE = 5 * 1024 * 1024;

    /**
     * 解析 multipart 表单
     *
     * @return key 为表单字段名，value 为字段值或图片相对路径
     */
    public static Map<String, String> parse(HttpServletRequest request) throws Exception {
        Map<String, String> data = new HashMap<>();

        DiskFileItemFactory factory = new DiskFileItemFactory();
        ServletFileUpload upload = new ServletFileUpload(factory);
        upload.setHeaderEncoding("UTF-8");   // 解决中文乱码
        upload.setFileSizeMax(MAX_SIZE);     // 超过会抛 FileSizeLimitExceededException

        List<FileItem> items = upload.parseRequest(request);
        for (FileItem item : items) {
            if (item.isFormField()) {
                // ---------- 普通表单字段 ----------
                data.put(item.getFieldName(), item.getString("UTF-8"));
            } else {
                // ---------- 图片文件 ----------
                String fileName = item.getName();
                if (fileName == null || fileName.trim().isEmpty()) {
                    continue; // 没有选择文件，跳过
                }

                // 取后缀名并校验
                String ext = "";
                int dot = fileName.lastIndexOf('.');
                if (dot >= 0) {
                    ext = fileName.substring(dot).toLowerCase();
                }
                if (!ext.matches("\\.(" + ALLOWED_EXT + ")")) {
                    throw new IllegalArgumentException("只支持 jpg、jpeg、png、gif、bmp、webp 格式的图片");
                }

                // 文件头（magic number）校验：防止把 .exe 等改名为 .jpg 绕过扩展名检查
                byte[] head = new byte[12];
                int len;
                try (InputStream in = item.getInputStream()) {
                    len = in.read(head, 0, head.length);
                }
                if (!hasValidImageHeader(head, len, ext)) {
                    throw new IllegalArgumentException("图片内容无效，请上传真实格式的图片文件");
                }

                // 用“时间戳 + 随机串”重命名，避免中文名和重名问题
                String stamp = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
                String random = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
                String newName = stamp + "_" + random + ext;

                // 找到项目 images 目录（部署后的真实路径）
                String realDir = request.getServletContext().getRealPath("/" + IMAGE_DIR);
                if (realDir == null) {
                    throw new IllegalStateException("无法定位图片保存目录，请检查 Tomcat 部署方式");
                }
                File dir = new File(realDir);
                if (!dir.exists() && !dir.mkdirs()) {
                    throw new IllegalStateException("图片保存目录创建失败：" + realDir);
                }

                // 保存文件
                item.write(new File(dir, newName));

                // 数据库只存相对路径，如 images/20261030213000_ab12cd34.jpg
                data.put(item.getFieldName(), IMAGE_DIR + "/" + newName);
            }
        }
        return data;
    }

    /**
     * 按扩展名核对图片文件头魔数，防止伪造扩展名上传非图片文件。
     * 不做完整病毒扫描（课程基线无外部杀毒引擎），但可拦截绝大多数"改后缀"的伪装文件。
     */
    private static boolean hasValidImageHeader(byte[] b, int len, String ext) {
        if (b == null || len < 4) {
            return false;
        }
        int u = 0xFF;
        switch (ext) {
            case ".jpg":
            case ".jpeg":
                return len >= 3 && (b[0] & u) == 0xFF && (b[1] & u) == 0xD8 && (b[2] & u) == 0xFF;
            case ".png":
                return len >= 8 && (b[0] & u) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47
                        && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A;
            case ".gif":
                return b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8';
            case ".bmp":
                return b[0] == 'B' && b[1] == 'M';
            case ".webp":
                return len >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                        && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
            default:
                return false;
        }
    }
}
