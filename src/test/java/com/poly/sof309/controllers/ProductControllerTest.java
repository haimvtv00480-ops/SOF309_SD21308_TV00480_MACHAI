package com.poly.sof309.controllers;

import com.poly.sof309.validation.CafeBusinessValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * [Y3] Unit Test JUnit 5 cho module Quan ly San pham (SanPhamServlet & FileUtil).
 */
public class ProductControllerTest {

    @ParameterizedTest
    @Tag("smoke")
    @DisplayName("TC_SP_02-06: Kiem tra gia tri bien them/sua san pham (tenSP, donGia, soLuongTon)")
    @CsvSource({
            "'Cà phê muối', '35000', '50', true, ''",
            "'Nước lọc miễn phí', '0', '0', true, ''",
            "'   ', '35000', '10', false, 'Tên sản phẩm không được để trống!'",
            "'Latte', '-1', '10', false, 'Đơn giá không được nhỏ hơn 0!'",
            "'Latte', '-0.01', '10', false, 'Đơn giá không được nhỏ hơn 0!'",
            "'Latte', '45000', '-1', false, 'Số lượng tồn không được nhỏ hơn 0!'"
    })
    public void testProductValidationBoundaries(String tenSP, String donGia, String soLuongTon,
                                                boolean expectedValid, String expectedError) {
        if (expectedValid) {
            assertDoesNotThrow(() -> CafeBusinessValidator.validateProduct(tenSP, donGia, soLuongTon));
        } else {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> CafeBusinessValidator.validateProduct(tenSP, donGia, soLuongTon));
            assertEquals(expectedError, ex.getMessage());
        }
    }

    @ParameterizedTest
    @Tag("regression")
    @DisplayName("TC_SP_07: Nem NumberFormatException khi soLuongTon khong phai so nguyen")
    @CsvSource({"'12.5'", "'abc'", "'100000000000000000'"})
    public void testProductInvalidIntegerStockThrowsNumberFormat(String invalidStock) {
        assertThrows(NumberFormatException.class,
                () -> CafeBusinessValidator.validateProduct("Tra dao", "30000", invalidStock));
    }

    @ParameterizedTest
    @Tag("regression")
    @DisplayName("TC_SP_08: Kiem tra dinh dang anh upload hop le va chan file doc hai")
    @CsvSource({
            "'latte.png', true",
            "'menu-item.JPG', true",
            "'coffee.webp', true",
            "'banner.gif', true",
            "'shell.jsp', false",
            "'malware.exe', false",
            "'script.svg', false"
    })
    public void testProductImageFilenameValidation(String filename, boolean expectedValid) {
        if (expectedValid) {
            assertDoesNotThrow(() -> CafeBusinessValidator.validateProductImageFilename(filename));
        } else {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> CafeBusinessValidator.validateProductImageFilename(filename));
            assertEquals("Ảnh sản phẩm chỉ hỗ trợ PNG, JPG, JPEG, WEBP hoặc GIF.", ex.getMessage());
        }
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_SP_09-10: Tu dong ghi LichSuGiaSanPham chi khi don gia thay doi")
    public void testPriceHistoryTrigger() {
        assertTrue(CafeBusinessValidator.shouldRecordPriceHistory(new BigDecimal("30000"), new BigDecimal("35000")));
        assertFalse(CafeBusinessValidator.shouldRecordPriceHistory(new BigDecimal("30000.00"), new BigDecimal("30000")));
    }

    @ParameterizedTest
    @Tag("regression")
    @DisplayName("TC_SP_11: Kiem tra bien nguong hang sap het LOW_STOCK_THRESHOLD = 10")
    @CsvSource({
            "0, true",
            "10, true",
            "11, false",
            "50, false"
    })
    public void testLowStockBoundary(int stock, boolean expectedLowStock) {
        assertEquals(expectedLowStock, CafeBusinessValidator.isLowStock(stock));
    }

    @Test
    @Tag("regression")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    @DisplayName("TC_SP_12-13: Chan xoa san pham da co lich su ban hoac lich su gia")
    public void testDeleteProductWithHistoryThrowsException() {
        assertDoesNotThrow(() -> CafeBusinessValidator.validateProductDeletion(false));
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> CafeBusinessValidator.validateProductDeletion(true));
        assertEquals("Không thể xóa sản phẩm đã có lịch sử bán, chi tiết đơn hàng hoặc lịch sử giá.", ex.getMessage());
    }

    @ParameterizedTest
    @Tag("regression")
    @DisplayName("TC_SP_14: Chi tai khoan ADMIN duoc bat/tat trang thai ban san pham")
    @CsvSource({
            "'ADMIN', true",
            "'admin', true",
            "'Quản lý', false",
            "'NhanVien', false",
            "'KHACHHANG', false"
    })
    public void testToggleProductSaleAdminOnly(String role, boolean expectedAllowed) {
        assertEquals(expectedAllowed, CafeBusinessValidator.canToggleProductSale(role));
    }
}
