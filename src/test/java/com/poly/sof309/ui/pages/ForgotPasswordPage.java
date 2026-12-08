package com.poly.sof309.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * [Y4] Page Object Model cho trang Quen mat khau (/views/auth/forgot-password.jsp).
 */
public class ForgotPasswordPage extends BasePage {

    private final By txtEmail = By.id("email");
    private final By btnSendOtp = By.cssSelector("#forgotPasswordSendForm button[type='submit']");
    private final By txtOtp = By.id("otp");
    private final By txtNewPassword = By.id("newPassword");
    private final By txtConfirmPassword = By.id("confirmPassword");
    private final By btnResetPassword = By.cssSelector(".otp-panel button.btn-login");
    private final By lblErrorMessage = By.cssSelector(".error-message");
    private final By lblSuccessMessage = By.cssSelector(".success-message");

    public ForgotPasswordPage(WebDriver driver) {
        super(driver);
    }

    public void open(String baseUrl) {
        driver.get(baseUrl + "/forgot-password");
    }

    public void requestOtp(String email) {
        type(txtEmail, email);
        click(btnSendOtp);
    }

    public void resetPassword(String otp, String newPassword, String confirmPassword) {
        type(txtOtp, otp);
        type(txtNewPassword, newPassword);
        type(txtConfirmPassword, confirmPassword);
        click(btnResetPassword);
    }

    public String getErrorMessage() {
        return getVisibleText(lblErrorMessage);
    }

    public String getSuccessMessage() {
        return getVisibleText(lblSuccessMessage);
    }
}
