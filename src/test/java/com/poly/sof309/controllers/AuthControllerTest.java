package com.poly.sof309.controllers;

import com.poly.sof309.validation.AuthValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import utils.OtpUtils;
import utils.PasswordUtils;
import utils.RoleUtils;

import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * [Y3] Unit Test JUnit 5 cho module Xac thuc & Phan quyen (QuanLyCafe).
 * Ap dung @ParameterizedTest + @CsvSource, assertThrows() va @Timeout.
 */
public class AuthControllerTest {

    @ParameterizedTest
    @Tag("smoke")
    @DisplayName("TC_AUTH_01-04 & TC_RBAC_03: Kiem tra chuan hoa vai tro va dieu huong trang chu")
    @CsvSource({
            "'Admin', '/dashboard', true, false, false, false",
            "'Quản lý', '/dashboard', true, false, false, false",
            "'NhanVien', '/nhanvien-home', false, true, false, false",
            "'GiaoHang', '/giaohang-home', false, false, true, false",
            "'KHACHHANG', '/customer-shop', false, false, false, true",
            "'unknown', '/login', false, false, false, false"
    })
    public void testRoleRouting(String role, String expectedHome, boolean isManager,
                                boolean isEmployee, boolean isDelivery, boolean isCustomer) {
        assertEquals(expectedHome, RoleUtils.homePath(role));
        assertEquals(isManager, RoleUtils.isManagerRole(role));
        assertEquals(isEmployee, RoleUtils.isEmployeeRole(role));
        assertEquals(isDelivery, RoleUtils.isDeliveryRole(role));
        assertEquals(isCustomer, RoleUtils.isCustomerRole(role));
    }

    @Test
    @Tag("smoke")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    @DisplayName("TC_AUTH_09: Kiem tra bam mat khau PBKDF2 va doi chieu an toan")
    public void testPasswordHashAndMatches() {
        String plain = "CafeTest@2026";
        String hashed = PasswordUtils.hash(plain);

        assertNotNull(hashed);
        assertTrue(PasswordUtils.isHashed(hashed));
        assertTrue(hashed.startsWith("PBKDF2$210000$"));
        assertTrue(PasswordUtils.matches(plain, hashed));
        assertFalse(PasswordUtils.matches("WrongPassword", hashed));
        assertFalse(PasswordUtils.matches(null, hashed));
    }

    @ParameterizedTest
    @Tag("regression")
    @DisplayName("TC_AUTH_10: Chong tan cong Open Redirect tren tham so returnUrl")
    @CsvSource(value = {
            "'/customer-shop', '/QuanLyCafe/customer-shop'",
            "'/customer-portal?tab=orders', '/QuanLyCafe/customer-portal?tab=orders'",
            "'https://evil.example/phish', null",
            "'//evil.example/phish', null",
            "'   ', null"
    }, nullValues = "null")
    public void testSanitizeReturnUrl(String returnUrl, String expected) {
        assertEquals(expected, AuthValidator.sanitizeReturnUrl("/QuanLyCafe", returnUrl));
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_AUTH_11: Kiem tra bien het phien khach hang 600 giay")
    public void testCustomerIdleTimeoutBoundary() {
        long baseTime = 1_700_000_000_000L;
        assertFalse(AuthValidator.isCustomerSessionExpired(baseTime, baseTime + 599_999L));
        assertTrue(AuthValidator.isCustomerSessionExpired(baseTime, baseTime + 600_000L));
    }

    @ParameterizedTest
    @Tag("regression")
    @DisplayName("TC_REG_01-05: Kiem tra bien dang ky khach hang")
    @CsvSource({
            "'Nguyen Van A', '0912345678', 'abc123', 'abc123', true, ''",
            "'   ', '0912345678', 'abc123', 'abc123', false, 'Họ tên, số điện thoại và mật khẩu không được để trống!'",
            "'Nguyen Van A', '', 'abc123', 'abc123', false, 'Họ tên, số điện thoại và mật khẩu không được để trống!'",
            "'Nguyen Van A', '0912345678', '12345', '12345', false, 'Mật khẩu phải có ít nhất 6 ký tự!'",
            "'Nguyen Van A', '0912345678', '123456', '654321', false, 'Xác nhận mật khẩu không khớp!'"
    })
    public void testRegisterValidationBoundaries(String hoTen, String sdt, String pass, String confirm,
                                                 boolean expectedValid, String expectedError) {
        Set<String> existingPhones = Set.of("0900000001");
        if (expectedValid) {
            assertDoesNotThrow(() -> AuthValidator.validateRegister(hoTen, sdt, pass, confirm, existingPhones));
        } else {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> AuthValidator.validateRegister(hoTen, sdt, pass, confirm, existingPhones));
            assertEquals(expectedError, ex.getMessage());
        }
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_REG_06: Nem ngoai le khi so dien thoai da ton tai tai khoan")
    public void testRegisterDuplicatePhoneThrowsException() {
        Set<String> existingPhones = Set.of("0900000001");
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> AuthValidator.validateRegister("Khach Cu", "0900000001", "123456", "123456", existingPhones));
        assertEquals("Số điện thoại này đã có tài khoản. Hãy đăng nhập.", ex.getMessage());
    }

    @ParameterizedTest
    @Tag("regression")
    @DisplayName("TC_PWD_01: Kiem tra dinh dang email quen mat khau")
    @CsvSource({
            "'khachhang@example.com', true",
            "'user.name+1@poly.edu.vn', true",
            "'khong-phai-email', false",
            "'a@b', false",
            "'   ', false"
    })
    public void testForgotPasswordEmailValidation(String email, boolean expectedValid) {
        assertEquals(expectedValid, AuthValidator.isValidEmail(email));
    }

    @Test
    @Tag("smoke")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    @DisplayName("TC_PWD_03: Sinh ma OTP 6 chu so hop le")
    public void testOtpGenerationFormat() {
        for (int i = 0; i < 100; i++) {
            String otp = OtpUtils.generateSixDigitCode();
            assertNotNull(otp);
            assertTrue(otp.matches("^\\d{6}$"), "OTP phai dung 6 chu so: " + otp);
        }
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_PWD_04-08: Kiem tra nghiep vu dat lai mat khau OTP (het han, sai qua 5 lan, thanh cong)")
    public void testResetPasswordOtpRules() {
        long now = 1_700_000_000_000L;
        long validExpiry = now + AuthValidator.OTP_TTL_MS;

        // Chua gui OTP
        assertThrows(IllegalStateException.class, () ->
                AuthValidator.validateResetPassword(null, null, null, 0, "a@b.com", "123456", "new123", "new123", now));

        // OTP het han
        IllegalStateException expiredEx = assertThrows(IllegalStateException.class, () ->
                AuthValidator.validateResetPassword("a@b.com", "123456", now - 1L, 0, "a@b.com", "123456", "new123", "new123", now));
        assertEquals("Mã xác thực đã hết hạn. Vui lòng gửi lại mã mới.", expiredEx.getMessage());

        // Nhap sai du 5 lan
        IllegalStateException maxAttemptEx = assertThrows(IllegalStateException.class, () ->
                AuthValidator.validateResetPassword("a@b.com", "123456", validExpiry, 5, "a@b.com", "123456", "new123", "new123", now));
        assertEquals("Bạn đã nhập sai quá nhiều lần. Vui lòng gửi lại mã mới.", maxAttemptEx.getMessage());

        // Thanh cong
        assertDoesNotThrow(() ->
                AuthValidator.validateResetPassword("a@b.com", "123456", validExpiry, 4, "a@b.com", "123456", "NewPass123", "NewPass123", now));
    }

    @ParameterizedTest
    @Tag("smoke")
    @DisplayName("TC_RBAC_01-07: Ma tran phan quyen AuthFilter theo vai tro va duong dan")
    @CsvSource({
            "'/dashboard', false, '', false",
            "'/QuanLyCafe/dashboard', false, '', false",
            "'/customer-shop', false, '', true",
            "'/dashboard', true, 'Quản lý', true",
            "'/dashboard', true, 'NhanVien', false",
            "'/views/sanpham/form.jsp', true, 'NhanVien', false",
            "'/sanpham', true, 'NhanVien', true",
            "'/giaohang-home', true, 'GiaoHang', true",
            "'/hoadon', true, 'GiaoHang', true",
            "'/sanpham', true, 'GiaoHang', false",
            "'/dashboard', true, 'KHACHHANG', false",
            "'/customer-shop', true, 'KHACHHANG', true"
    })
    public void testAuthorizationMatrix(String path, boolean loggedIn, String role, boolean expectedAllowed) {
        assertEquals(expectedAllowed, AuthValidator.canAccessPath(path, loggedIn, role));
    }
}
