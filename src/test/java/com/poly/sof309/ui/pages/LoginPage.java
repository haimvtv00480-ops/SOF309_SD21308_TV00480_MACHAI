package com.poly.sof309.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * [Y4] Page Object Model cho trang Dang nhap (/views/auth/login.jsp).
 */
public class LoginPage extends BasePage {

    private final By txtLoginId = By.id("loginId");
    private final By txtPassword = By.id("password");
    private final By btnLogin = By.cssSelector("button.btn-login");
    private final By lnkRegister = By.cssSelector("a.btn-register");
    private final By lnkForgotPassword = By.cssSelector(".auth-links a");
    private final By lblErrorMessage = By.cssSelector(".error-message");
    private final By lblSuccessMessage = By.cssSelector(".success-message");
    private final By lblSessionExpired = By.cssSelector(".session-expired-message");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public void open(String baseUrl) {
        driver.get(baseUrl + "/login");
    }

    public void enterLoginId(String loginId) {
        type(txtLoginId, loginId);
    }

    public void enterPassword(String password) {
        type(txtPassword, password);
    }

    public void clickLogin() {
        click(btnLogin);
    }

    public void login(String loginId, String password) {
        enterLoginId(loginId);
        enterPassword(password);
        clickLogin();
    }

    public void goToRegister() {
        click(lnkRegister);
    }

    public void goToForgotPassword() {
        click(lnkForgotPassword);
    }

    public String getErrorMessage() {
        return getVisibleText(lblErrorMessage);
    }

    public String getSuccessMessage() {
        return getVisibleText(lblSuccessMessage);
    }

    public String getSessionExpiredMessage() {
        return getVisibleText(lblSessionExpired);
    }
}
