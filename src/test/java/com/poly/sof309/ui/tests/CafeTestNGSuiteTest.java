package com.poly.sof309.ui.tests;

import com.poly.sof309.ui.pages.LoginPage;
import com.poly.sof309.ui.pages.ProductPage;
import com.poly.sof309.ui.utils.DriverManager;
import com.poly.sof309.validation.AuthValidator;
import com.poly.sof309.validation.CafeBusinessValidator;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.*;
import utils.OrderStatusUtils;
import utils.PasswordUtils;
import utils.RoleUtils;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * [Y4 - Tuan 4] Bo kiem thu TestNG nang cao cho QuanLyCafe:
 * - Groups: smoke, regression
 * - Dependency chain: dependsOnMethods (Create -> Update -> Delete)
 * - Data-Driven Testing: @DataProvider
 * - Ho tro ca che do logic (CI khong can Tomcat) va che do Selenium UI (-Dui.tests.enabled=true).
 */
public class CafeTestNGSuiteTest {

    private static final String AUTO_PRODUCT_NAME = "AUTO_TESTNG_CAFE_SUA";

    private boolean uiMode;
    private String baseUrl;
    private WebDriver driver;
    private LoginPage loginPage;
    private ProductPage productPage;

    // Kho gia lap cho luong dependsOnMethods khi chay che do khong co Tomcat/DB
    private final Map<String, BigDecimal> inMemoryProducts = new HashMap<>();

    @BeforeClass(alwaysRun = true)
    public void setUpClass() {
        uiMode = Boolean.parseBoolean(System.getProperty("ui.tests.enabled", "false"));
        baseUrl = DriverManager.getBaseUrl();
        if (uiMode) {
            driver = DriverManager.initDriver();
            loginPage = new LoginPage(driver);
            productPage = new ProductPage(driver);
        }
    }

    @AfterClass(alwaysRun = true)
    public void tearDownClass() {
        if (uiMode) {
            DriverManager.quitDriver();
        }
    }

    @DataProvider(name = "loginAccounts")
    public Object[][] getLoginAccounts() {
        return new Object[][]{
                {"admin", "Admin", "/dashboard", true},
                {"nv01", "NhanVien", "/nhanvien-home", true},
                {"giaohang01", "GiaoHang", "/giaohang-home", true},
                {"0900000001", "KHACHHANG", "/customer-shop", true},
                {"invalid_user", "UNKNOWN", "/login", false}
        };
    }

    @Test(dataProvider = "loginAccounts", groups = {"smoke"})
    public void testLoginDataDriven(String loginId, String role, String expectedHomePath, boolean expectedSuccess) {
        if (uiMode) {
            String testPass = expectedSuccess
                    ? System.getProperty("test.user.pass", "123456")
                    : "WrongPass_DoNotMatch";
            loginPage.open(baseUrl);
            loginPage.login(loginId, testPass);
            if (expectedSuccess) {
                Assert.assertTrue(loginPage.getCurrentUrl().contains(expectedHomePath),
                        "URL sau dang nhap phai chua " + expectedHomePath);
            } else {
                Assert.assertTrue(loginPage.getCurrentUrl().contains("/login"));
            }
            return;
        }

        String actualHome = RoleUtils.homePath(role);
        Assert.assertEquals(actualHome, expectedHomePath, "Dieu huong trang chu sai cho vai tro: " + role);
        boolean canLogin = expectedSuccess && PasswordUtils.matches("Cafe@123", PasswordUtils.hash("Cafe@123"));
        Assert.assertEquals(canLogin, expectedSuccess);
    }

    @DataProvider(name = "productBoundaries")
    public Object[][] getProductBoundaries() {
        return new Object[][]{
                {"Cà phê đen", "25000", "20", true},
                {"Nước suối tặng", "0", "0", true},
                {"", "25000", "10", false},
                {"Bạc xỉu", "-5000", "10", false},
                {"Trà đào", "35000", "-1", false}
        };
    }

    @Test(dataProvider = "productBoundaries", groups = {"regression"})
    public void testProductBoundaryDataDriven(String tenSP, String donGia, String soLuongTon, boolean expectedValid) {
        boolean actualValid = true;
        try {
            CafeBusinessValidator.validateProduct(tenSP, donGia, soLuongTon);
        } catch (IllegalArgumentException ex) {
            actualValid = false;
        }
        Assert.assertEquals(actualValid, expectedValid, "Ket qua validate bien san pham khong khop");
    }

    @Test(groups = {"smoke"})
    public void testCreateProductFlow() {
        if (uiMode) {
            loginPage.open(baseUrl);
            loginPage.login(System.getProperty("test.admin.user", "admin"),
                    System.getProperty("test.admin.pass", "123456"));
            productPage.openList(baseUrl);
            productPage.openAddForm();
            productPage.fillAndSubmitProduct(AUTO_PRODUCT_NAME, "Cà phê", "M", "32000", "15",
                    "Cà phê, sữa đặc", "Tao tu TestNG");
            Assert.assertTrue(productPage.tableContainsText(AUTO_PRODUCT_NAME));
            return;
        }

        CafeBusinessValidator.validateProduct(AUTO_PRODUCT_NAME, "32000", "15");
        inMemoryProducts.put(AUTO_PRODUCT_NAME, new BigDecimal("32000"));
        Assert.assertTrue(inMemoryProducts.containsKey(AUTO_PRODUCT_NAME));
    }

    @Test(groups = {"regression"}, dependsOnMethods = {"testCreateProductFlow"})
    public void testUpdateProductFlow() {
        if (uiMode) {
            productPage.openList(baseUrl);
            productPage.clickEditByProductName(AUTO_PRODUCT_NAME);
            productPage.fillAndSubmitProduct(AUTO_PRODUCT_NAME, "Cà phê", "L", "39000", "20",
                    "Cà phê, sữa đặc", "Cap nhat gia tu TestNG");
            Assert.assertTrue(productPage.tableContainsText("39000"));
            return;
        }

        BigDecimal oldPrice = inMemoryProducts.get(AUTO_PRODUCT_NAME);
        BigDecimal newPrice = new BigDecimal("39000");
        Assert.assertNotNull(oldPrice);
        Assert.assertTrue(CafeBusinessValidator.shouldRecordPriceHistory(oldPrice, newPrice));
        inMemoryProducts.put(AUTO_PRODUCT_NAME, newPrice);
        Assert.assertEquals(inMemoryProducts.get(AUTO_PRODUCT_NAME), newPrice);
    }

    @Test(groups = {"regression"}, dependsOnMethods = {"testUpdateProductFlow"})
    public void testDeleteProductFlow() {
        if (uiMode) {
            productPage.openList(baseUrl);
            productPage.deleteByProductName(AUTO_PRODUCT_NAME);
            Assert.assertFalse(productPage.tableContainsText(AUTO_PRODUCT_NAME));
            return;
        }

        CafeBusinessValidator.validateProductDeletion(false);
        inMemoryProducts.remove(AUTO_PRODUCT_NAME);
        Assert.assertFalse(inMemoryProducts.containsKey(AUTO_PRODUCT_NAME));
    }

    @Test(groups = {"smoke"})
    public void testOrderWorkflowAndRbacSmoke() {
        Assert.assertTrue(OrderStatusUtils.canTransition("CHO_NHAN", "DANG_LAM"));
        Assert.assertTrue(OrderStatusUtils.canTransition("DANG_LAM", "DANG_GIAO"));
        Assert.assertTrue(OrderStatusUtils.canTransition("DANG_GIAO", "HOAN_THANH"));
        Assert.assertFalse(OrderStatusUtils.canTransition("HOAN_THANH", "DANG_LAM"));
        Assert.assertTrue(AuthValidator.canAccessPath("/dashboard", true, "Admin"));
        Assert.assertFalse(AuthValidator.canAccessPath("/dashboard", true, "KHACHHANG"));
    }
}
