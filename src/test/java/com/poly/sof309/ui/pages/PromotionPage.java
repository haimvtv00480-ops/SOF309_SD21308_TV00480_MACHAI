package com.poly.sof309.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * [Y4] Page Object Model cho trang Quan ly Khuyen mai (/views/khuyenmai/form.jsp).
 */
public class PromotionPage extends BasePage {

    private final By txtTenKM = By.id("tenKM");
    private final By rdoPercent = By.cssSelector("input[name='loaiGiamGiaChoice'][value='PERCENT']");
    private final By rdoAmount = By.cssSelector("input[name='loaiGiamGiaChoice'][value='AMOUNT']");
    private final By txtPhanTramGiam = By.id("phanTramGiam");
    private final By txtMucGiamToiDa = By.id("mucGiamToiDa");
    private final By txtSoTienGiam = By.id("soTienGiam");
    private final By txtNgayBatDau = By.id("ngayBatDau");
    private final By txtNgayKetThuc = By.id("ngayKetThuc");
    private final By txtMoTa = By.id("moTa");
    private final By btnSave = By.cssSelector("button.btn-save");
    private final By lblError = By.cssSelector(".alert-error");

    public PromotionPage(WebDriver driver) {
        super(driver);
    }

    public void openAddForm(String baseUrl) {
        driver.get(baseUrl + "/khuyenmai?action=add");
    }

    public void createPercentPromotion(String tenKM, String phanTram, String mucGiamToiDa,
                                       String ngayBatDau, String ngayKetThuc, String moTa) {
        type(txtTenKM, tenKM);
        click(rdoPercent);
        type(txtPhanTramGiam, phanTram);
        type(txtMucGiamToiDa, mucGiamToiDa);
        type(txtNgayBatDau, ngayBatDau);
        type(txtNgayKetThuc, ngayKetThuc);
        type(txtMoTa, moTa);
        click(btnSave);
    }

    public void createAmountPromotion(String tenKM, String soTienGiam,
                                      String ngayBatDau, String ngayKetThuc, String moTa) {
        type(txtTenKM, tenKM);
        click(rdoAmount);
        type(txtSoTienGiam, soTienGiam);
        type(txtNgayBatDau, ngayBatDau);
        type(txtNgayKetThuc, ngayKetThuc);
        type(txtMoTa, moTa);
        click(btnSave);
    }

    public String getErrorMessage() {
        return getVisibleText(lblError);
    }
}
