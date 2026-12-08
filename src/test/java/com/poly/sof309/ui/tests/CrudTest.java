package com.poly.sof309.ui.tests;

import com.poly.sof309.ui.pages.EmployeePage;
import com.poly.sof309.ui.pages.LoginPage;
import com.poly.sof309.ui.pages.ProductPage;
import com.poly.sof309.ui.pages.PromotionPage;
import com.poly.sof309.ui.utils.DriverManager;
import com.poly.sof309.ui.utils.ScreenshotOnFailureExtension;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openqa.selenium.WebDriver;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * [Y4] Kich ban Selenium UI CRUD (POM) cho San pham, Khuyen mai va Nhan vien (QuanLyCafe).
 */
@ExtendWith(ScreenshotOnFailureExtension.class)
@EnabledIfSystemProperty(named = "ui.tests.enabled", matches = "true")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class CrudTest {

    private static final String AUTO_PRODUCT_NAME = "AUTO_TEST_CAFE_MUOI";

    private WebDriver driver;
    private String baseUrl;
    private LoginPage loginPage;
    private ProductPage productPage;
    private PromotionPage promotionPage;
    private EmployeePage employeePage;

    @BeforeEach
    public void setUp() {
        driver = DriverManager.initDriver();
        baseUrl = DriverManager.getBaseUrl();
        loginPage = new LoginPage(driver);
        productPage = new ProductPage(driver);
        promotionPage = new PromotionPage(driver);
        employeePage = new EmployeePage(driver);
        loginAsAdmin();
    }

    @AfterEach
    public void tearDown() {
        DriverManager.quitDriver();
    }

    private void loginAsAdmin() {
        String adminUser = System.getProperty("test.admin.user", "admin");
        String adminPass = System.getProperty("test.admin.pass", "123456");
        loginPage.open(baseUrl);
        loginPage.login(adminUser, adminPass);
    }

    @Test
    @Order(1)
    @Tag("smoke")
    @DisplayName("TC_SP_02: Them moi san pham thanh cong tren giao dien")
    public void testCreateProductSuccessUI() {
        productPage.openList(baseUrl);
        productPage.openAddForm();
        productPage.fillAndSubmitProduct(
                AUTO_PRODUCT_NAME, "Cà phê", "M", "35000", "25",
                "Cà phê phin, kem muối", "Sản phẩm kiểm thử tự động");

        assertTrue(productPage.getCurrentUrl().contains("/sanpham"));
        assertTrue(productPage.tableContainsText(AUTO_PRODUCT_NAME),
                "San pham vua tao phai xuat hien trong bang danh sach");
    }

    @Test
    @Order(2)
    @Tag("regression")
    @DisplayName("TC_SP_09: Cap nhat gia san pham thanh cong tren giao dien")
    public void testUpdateProductPriceUI() {
        productPage.openList(baseUrl);
        productPage.clickEditByProductName(AUTO_PRODUCT_NAME);
        productPage.fillAndSubmitProduct(
                AUTO_PRODUCT_NAME, "Cà phê", "L", "42000", "30",
                "Cà phê phin, kem muối", "Cập nhật giá tự động");

        assertTrue(productPage.tableContainsText("42000"),
                "Don gia moi 42000 phai duoc cap nhat tren bang");
    }

    @Test
    @Order(3)
    @Tag("regression")
    @DisplayName("TC_SP_12: Xoa san pham kiem thu sau khi tao thanh cong")
    public void testDeleteProductUI() {
        productPage.openList(baseUrl);
        productPage.deleteByProductName(AUTO_PRODUCT_NAME);

        assertFalse(productPage.tableContainsText(AUTO_PRODUCT_NAME),
                "San pham da xoa khong duoc con trong bang");
    }

    @Test
    @Order(4)
    @Tag("regression")
    @DisplayName("TC_KM_03: Tao khuyen mai PERCENT bien 100% bao loi tren giao dien")
    public void testPromotionInvalidPercentBoundaryUI() {
        promotionPage.openAddForm(baseUrl);
        promotionPage.createPercentPromotion(
                "AUTO_KM_INVALID", "100", "50000", "2026-12-01", "2026-12-31", "Test biên 100%");

        assertTrue(promotionPage.getErrorMessage().contains("Phần trăm giảm phải lớn hơn 0 và nhỏ hơn 100"),
                "Phai bao loi bien phan tram giam khong hop le");
    }

    @Test
    @Order(5)
    @Tag("regression")
    @DisplayName("TC_NV_02: Them nhan vien duoi 18 tuoi bao loi tren giao dien")
    public void testEmployeeUnderageValidationUI() {
        String underageDob = LocalDate.now().minusYears(18).plusDays(1).toString();
        employeePage.openAddForm(baseUrl);
        employeePage.fillAndSubmitEmployee(
                "Nhan Vien Duoi 18", underageDob, LocalDate.now().toString(),
                "Nam", "0911223344", "nv17@example.com", "Can Tho", "Pha chế", "6500000");

        assertTrue(employeePage.getErrorMessage().contains("Nhân viên phải đủ 18 tuổi trở lên"),
                "Phai bao loi nhan vien chua du 18 tuoi");
    }
}
