package com.poly.sof309.validation;

import utils.RoleUtils;

import java.util.Set;

/**
 * Pure business validation rules extracted from QuanLyCafe Auth servlets and AuthFilter
 * to support isolated JUnit 5 unit testing without database or servlet container dependencies.
 */
public final class AuthValidator {

    public static final int MIN_PASSWORD_LENGTH = 6;
    public static final int CUSTOMER_IDLE_TIMEOUT_SECONDS = 600;
    public static final long OTP_TTL_MS = 5 * 60 * 1000L;
    public static final int MAX_OTP_ATTEMPTS = 5;

    private AuthValidator() {
    }

    public static void validateRegister(String hoTen, String sdt, String matKhau,
                                        String xacNhanMatKhau, Set<String> existingPhones) {
        if (isBlank(hoTen) || isBlank(sdt) || isBlank(matKhau) || isBlank(xacNhanMatKhau)) {
            throw new IllegalArgumentException("Họ tên, số điện thoại và mật khẩu không được để trống!");
        }
        String trimmedPass = matKhau.trim();
        String trimmedConfirm = xacNhanMatKhau.trim();
        if (!trimmedPass.equals(trimmedConfirm)) {
            throw new IllegalArgumentException("Xác nhận mật khẩu không khớp!");
        }
        if (trimmedPass.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự!");
        }
        if (existingPhones != null && existingPhones.contains(sdt.trim())) {
            throw new IllegalStateException("Số điện thoại này đã có tài khoản. Hãy đăng nhập.");
        }
    }

    public static boolean isValidEmail(String email) {
        if (isBlank(email)) {
            return false;
        }
        return email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }

    public static void validateResetPassword(String sessionEmail, String sessionOtp, Long expiresAt,
                                             int attempts, String requestEmail, String inputOtp,
                                             String newPassword, String confirmPassword, long nowMillis) {
        if (isBlank(sessionEmail) || isBlank(sessionOtp) || expiresAt == null) {
            throw new IllegalStateException("Vui lòng yêu cầu mã xác thực trước.");
        }
        String targetEmail = isBlank(requestEmail) ? sessionEmail.trim() : requestEmail.trim();
        if (!sessionEmail.trim().equalsIgnoreCase(targetEmail)) {
            throw new IllegalArgumentException("Email không khớp với yêu cầu đã gửi mã.");
        }
        if (nowMillis > expiresAt) {
            throw new IllegalStateException("Mã xác thực đã hết hạn. Vui lòng gửi lại mã mới.");
        }
        if (attempts >= MAX_OTP_ATTEMPTS) {
            throw new IllegalStateException("Bạn đã nhập sai quá nhiều lần. Vui lòng gửi lại mã mới.");
        }
        if (isBlank(inputOtp) || !sessionOtp.trim().equals(inputOtp.trim())) {
            throw new IllegalArgumentException("Mã xác thực không đúng.");
        }
        if (isBlank(newPassword) || newPassword.trim().length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Mật khẩu mới phải có ít nhất 6 ký tự.");
        }
        if (confirmPassword == null || !newPassword.trim().equals(confirmPassword.trim())) {
            throw new IllegalArgumentException("Xác nhận mật khẩu không khớp.");
        }
    }

    public static String sanitizeReturnUrl(String contextPath, String returnUrl) {
        if (isBlank(returnUrl)) {
            return null;
        }
        String trimmed = returnUrl.trim();
        if (!trimmed.startsWith("/") || trimmed.startsWith("//")) {
            return null;
        }
        String prefix = contextPath == null ? "" : contextPath;
        return prefix + trimmed;
    }

    public static boolean isCustomerSessionExpired(long lastActivityMillis, long nowMillis) {
        return nowMillis - lastActivityMillis >= CUSTOMER_IDLE_TIMEOUT_SECONDS * 1000L;
    }

    public static String normalizeLegacyContextPath(String path) {
        if (path == null) {
            return "";
        }
        if ("/QuanLyCafe".equals(path)) {
            return "/";
        }
        if (path.startsWith("/QuanLyCafe/")) {
            return path.substring("/QuanLyCafe".length());
        }
        return path;
    }

    public static boolean canAccessPath(String rawPath, boolean loggedIn, String role) {
        String path = normalizeLegacyContextPath(rawPath);
        if ("/customer-shop".equals(path) || path.startsWith("/views/customer/")) {
            return !loggedIn || RoleUtils.isCustomerRole(role);
        }
        if (path.startsWith("/views/khuyenmai/form") || path.startsWith("/views/sanpham/form")) {
            return loggedIn && RoleUtils.isManagerRole(role);
        }
        if ("/dashboard".equals(path)
                || path.startsWith("/views/dashboard/")
                || path.startsWith("/views/taikhoan/")
                || path.startsWith("/views/khachhang/")
                || path.startsWith("/views/nhanvien/list")
                || path.startsWith("/views/nhanvien/form")
                || "/taikhoan".equals(path)
                || "/khachhang".equals(path)
                || "/nhanvien".equals(path)
                || "/dathang".equals(path)) {
            return loggedIn && RoleUtils.isManagerRole(role);
        }
        if ("/hoadon".equals(path) || path.startsWith("/views/hoadon/")) {
            return loggedIn && (RoleUtils.isEmployeeRole(role)
                    || RoleUtils.isDeliveryRole(role)
                    || RoleUtils.isManagerRole(role));
        }
        if ("/giaohang-home".equals(path) || "/giaohang-donhang".equals(path) || path.startsWith("/views/giaohang/")) {
            return loggedIn && (RoleUtils.isDeliveryRole(role) || RoleUtils.isManagerRole(role));
        }
        if ("/sanpham".equals(path) || "/khuyenmai".equals(path) || "/nhanvien-home".equals(path)) {
            return loggedIn && (RoleUtils.isEmployeeRole(role) || RoleUtils.isManagerRole(role));
        }
        return loggedIn;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
