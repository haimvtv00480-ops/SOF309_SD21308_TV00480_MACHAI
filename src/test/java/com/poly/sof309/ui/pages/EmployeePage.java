package com.poly.sof309.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.Select;

/**
 * [Y4] Page Object Model cho trang Quan ly Nhan vien (/views/nhanvien/form.jsp).
 */
public class EmployeePage extends BasePage {

    private final By txtHoTen = By.id("hoTen");
    private final By txtNgaySinh = By.id("ngaySinh");
    private final By txtNgayVaoLam = By.id("ngayVaoLam");
    private final By cboGioiTinh = By.id("gioiTinh");
    private final By txtSdt = By.id("sdt");
    private final By txtEmail = By.id("email");
    private final By txtDiaChi = By.id("diaChi");
    private final By txtChucVu = By.id("chucVu");
    private final By txtLuong = By.id("luong");
    private final By btnSave = By.cssSelector("button.btn-save");
    private final By lblError = By.cssSelector(".alert-error");

    public EmployeePage(WebDriver driver) {
        super(driver);
    }

    public void openAddForm(String baseUrl) {
        driver.get(baseUrl + "/nhanvien?action=add");
    }

    public void fillAndSubmitEmployee(String hoTen, String ngaySinh, String ngayVaoLam,
                                      String gioiTinh, String sdt, String email,
                                      String diaChi, String chucVu, String luong) {
        type(txtHoTen, hoTen);
        type(txtNgaySinh, ngaySinh);
        type(txtNgayVaoLam, ngayVaoLam);
        if (gioiTinh != null && !gioiTinh.isEmpty()) {
            new Select(waitVisible(cboGioiTinh)).selectByValue(gioiTinh);
        }
        type(txtSdt, sdt);
        type(txtEmail, email);
        type(txtDiaChi, diaChi);
        type(txtChucVu, chucVu);
        type(txtLuong, luong);
        click(btnSave);
    }

    public String getErrorMessage() {
        return getVisibleText(lblError);
    }
}
