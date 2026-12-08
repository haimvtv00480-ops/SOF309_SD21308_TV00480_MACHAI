package com.poly.sof309.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * [Y4] Page Object Model cho trang Dang ky khach hang (/views/auth/register.jsp).
 */
public class RegisterPage extends BasePage {

    private final By txtHoTen = By.id("hoTen");
    private final By txtSdt = By.id("sdt");
    private final By txtMatKhau = By.id("matKhau");
    private final By txtXacNhanMatKhau = By.id("xacNhanMatKhau");
    private final By txtEmail = By.id("email");
    private final By txtDiaChi = By.id("diaChi");
    private final By btnRegister = By.cssSelector("button.btn-register");
    private final By lblErrorMessage = By.cssSelector(".error-message");

    public RegisterPage(WebDriver driver) {
        super(driver);
    }

    public void open(String baseUrl) {
        driver.get(baseUrl + "/register");
    }

    public void register(String hoTen, String sdt, String matKhau,
                         String xacNhanMatKhau, String email, String diaChi) {
        type(txtHoTen, hoTen);
        type(txtSdt, sdt);
        type(txtMatKhau, matKhau);
        type(txtXacNhanMatKhau, xacNhanMatKhau);
        type(txtEmail, email);
        type(txtDiaChi, diaChi);
        click(btnRegister);
    }

    public String getErrorMessage() {
        return getVisibleText(lblErrorMessage);
    }
}
