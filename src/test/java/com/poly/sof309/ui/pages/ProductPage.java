package com.poly.sof309.ui.pages;

import org.openqa.selenium.Alert;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

/**
 * [Y4] Page Object Model cho trang Quan ly San pham (/views/sanpham/list.jsp & form.jsp).
 */
public class ProductPage extends BasePage {

    private final By btnAddProduct = By.cssSelector("a.btn-add");
    private final By txtSearchKeyword = By.name("keyword");
    private final By chkLowStock = By.name("lowStock");
    private final By btnSearch = By.cssSelector("button.btn-icon-search");
    private final By tblProductBody = By.cssSelector("table.data-table tbody");

    private final By txtTenSP = By.id("tenSP");
    private final By txtLoaiSP = By.id("loaiSP");
    private final By txtSizeSP = By.id("sizeSP");
    private final By txtDonGia = By.id("donGia");
    private final By txtSoLuongTon = By.id("soLuongTon");
    private final By txtThanhPhan = By.id("thanhPhan");
    private final By txtMoTa = By.id("moTa");
    private final By btnSave = By.cssSelector("button.btn-save");
    private final By lblError = By.cssSelector(".alert-error");
    private final By lblSuccess = By.cssSelector(".alert-success");

    public ProductPage(WebDriver driver) {
        super(driver);
    }

    public void openList(String baseUrl) {
        driver.get(baseUrl + "/sanpham");
    }

    public void openAddForm() {
        click(btnAddProduct);
    }

    public void search(String keyword, boolean lowStockOnly) {
        type(txtSearchKeyword, keyword);
        boolean checked = waitVisible(chkLowStock).isSelected();
        if (checked != lowStockOnly) {
            click(chkLowStock);
        }
        click(btnSearch);
    }

    public void fillAndSubmitProduct(String tenSP, String loaiSP, String sizeSP,
                                     String donGia, String soLuongTon,
                                     String thanhPhan, String moTa) {
        type(txtTenSP, tenSP);
        type(txtLoaiSP, loaiSP);
        type(txtSizeSP, sizeSP);
        type(txtDonGia, donGia);
        type(txtSoLuongTon, soLuongTon);
        type(txtThanhPhan, thanhPhan);
        type(txtMoTa, moTa);
        click(btnSave);
    }

    public boolean tableContainsText(String expectedText) {
        return waitVisible(tblProductBody).getText().contains(expectedText);
    }

    public void clickEditByProductName(String productName) {
        By editLink = By.xpath("//table[contains(@class,'data-table')]//tr[td[normalize-space()='"
                + productName + "']]//a[contains(@class,'btn-edit')]");
        click(editLink);
    }

    public void deleteByProductName(String productName) {
        By deleteLink = By.xpath("//table[contains(@class,'data-table')]//tr[td[normalize-space()='"
                + productName + "']]//a[contains(@class,'btn-delete')]");
        click(deleteLink);
        Alert alert = wait.until(ExpectedConditions.alertIsPresent());
        alert.accept();
    }

    public String getErrorMessage() {
        return getVisibleText(lblError);
    }

    public String getSuccessMessage() {
        return getVisibleText(lblSuccess);
    }
}
