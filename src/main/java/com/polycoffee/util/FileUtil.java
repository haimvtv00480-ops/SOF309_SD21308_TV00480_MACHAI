package com.polycoffee.util;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;
import utils.UploadPathUtil;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

/**
 * Upload helper dùng chung cho ứng dụng web.
 * Ảnh được lưu ngoài thư mục triển khai để không mất khi Tomcat redeploy.
 */
public final class FileUtil {

    private FileUtil() {
    }

    public static String upload(HttpServletRequest request, String name)
            throws IOException, ServletException {
        Part part = request.getPart(name);
        if (part == null || part.getSize() <= 0) {
            return null;
        }

        String submittedName = part.getSubmittedFileName();
        if (submittedName == null || submittedName.trim().isEmpty()) {
            return null;
        }

        String safeName = new File(submittedName).getName();
        int dot = safeName.lastIndexOf('.');
        String extension = dot >= 0 ? safeName.substring(dot).toLowerCase(Locale.ROOT) : "";
        if (!extension.matches("\\.(png|jpg|jpeg|webp|gif)")) {
            throw new ServletException("Ảnh sản phẩm chỉ hỗ trợ PNG, JPG, JPEG, WEBP hoặc GIF.");
        }

        File uploadDir = UploadPathUtil.productUploadDir();
        Files.createDirectories(uploadDir.toPath());

        String fileName = "product-" + UUID.randomUUID() + extension;
        Path destination = uploadDir.toPath().resolve(fileName).normalize();
        if (!destination.getParent().equals(uploadDir.getCanonicalFile().toPath())) {
            throw new IOException("Đường dẫn lưu ảnh không hợp lệ.");
        }

        try (var input = part.getInputStream()) {
            Files.copy(input, destination, StandardCopyOption.REPLACE_EXISTING);
        }
        return "/uploads/" + fileName;
    }

    public static boolean delete(HttpServletRequest request, String fileName) throws IOException {
        if (fileName == null || fileName.trim().isEmpty()) {
            return false;
        }

        String safeName = new File(fileName).getName();
        File uploadDir = UploadPathUtil.productUploadDir().getCanonicalFile();
        Path file = uploadDir.toPath().resolve(safeName).normalize();
        if (!file.getParent().equals(uploadDir.toPath())) {
            return false;
        }
        return Files.deleteIfExists(file);
    }
}
