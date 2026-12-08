package com.poly.sof309.ui.tests;

import com.poly.sof309.ui.pages.ForgotPasswordPage;
import com.poly.sof309.ui.pages.LoginPage;
import com.poly.sof309.ui.pages.RegisterPage;
import com.poly.sof309.ui.utils.DriverManager;
import com.poly.sof309.ui.utils.ScreenshotOnFailureExtension;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openqa.selenium.WebDriver;

import static org.junit.jupiter.api.Assertions.*;

/**
 * [Y4] Kich ban Selenium UI Test (POM) cho Xac thuc QuanLyCafe.
 * Chay bang lenh: mvn test -Dui.tests.enabled=true -Dapp.baseUrl=http://localhost:8080/QuanLyCafe
 */
@ExtendWith(ScreenshotOnFailureExtension.class)
@EnabledIfSystemProperty(named = "ui.tests.enabled", matches = "true")
public class LoginTest {

    private WebDriver driver;
    private LoginPage loginPage;
    private RegisterPage registerPage;
    private ForgotPasswordPage forgotPasswordPage;
    private String baseUrl;

    @BeforeEach
    public void setUp() {
        driver = DriverManager.initDriver();
        baseUrl = DriverManager.getBaseUrl();
        loginPage = new LoginPage(driver);
        registerPage = new RegisterPage(driver);
        forgotPasswordPage = new ForgotPasswordPage(driver);
    }

    @AfterEach
    public void tearDown() {
        DriverManager.quitDriver();
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_AUTH_01: Dang nhap thanh cong vai tro Admin chuyen ve /dashboard")
    public void testAdminLoginSuccessUI() {
        String adminUser = System.getProperty("test.admin.user", "admin");
        String adminPass = System.getProperty("test.admin.pass", "123456");

        loginPage.open(baseUrl);
        loginPage.login(adminUser, adminPass);

        assertTrue(loginPage.getCurrentUrl().contains("/dashboard"),
                "Admin dang nhap thanh cong phai chuyen ve /dashboard");
    }

    @ParameterizedTest
    @Tag("regression")
    @DisplayName("TC_AUTH_07: Dang nhap that bai voi cac bo du lieu sai")
    @CsvSource({
            "'admin', 'WrongPass_DoNotMatch'",
            "'0999999999', '123456'",
            "'nonexistent_user', 'Invalid123'"
    })
    public void testLoginInvalidCredentialsUI(String loginId, String password) {
        loginPage.open(baseUrl);
        loginPage.login(loginId, password);

        assertTrue(loginPage.getCurrentUrl().contains("/login"),
                "Dang nhap that bai phai giu nguyen trang /login");
        assertTrue(loginPage.getErrorMessage().contains("Sai số điện thoại hoặc mật khẩu"),
                "Phai hien thi thong bao loi dang nhap");
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_REG_05: Dang ky that bai khi xac nhan mat khau khong khop")
    public void testRegisterPasswordMismatchUI() {
        registerPage.open(baseUrl);
        registerPage.register("Khach Auto Test", "0987654321", "Pass1234", "Pass5678",
                "autotest@example.com", "Can Tho");

        assertTrue(registerPage.getErrorMessage().contains("Xác nhận mật khẩu không khớp"),
                "Phai bao loi xac nhan mat khau khong khop");
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_PWD_02: Quen mat khau bao loi khi email khong ton tai")
    public void testForgotPasswordUnknownEmailUI() {
        forgotPasswordPage.open(baseUrl);
        forgotPasswordPage.requestOtp("unknown_user_9999@example.com");

        assertTrue(forgotPasswordPage.getErrorMessage().contains("Không tìm thấy tài khoản"),
                "Phai bao loi khong tim thay tai khoan gan voi email");
    }
}
