package com.poly.sof309.controllers;

import com.poly.sof309.validation.CafeBusinessValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import utils.OrderStatusUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * [Y3] Unit Test JUnit 5 cho module Khuyen mai, Nhan vien, Tai khoan va Hoa don.
 */
public class PromotionAndOrderControllerTest {

    @ParameterizedTest
    @Tag("smoke")
    @DisplayName("TC_KM_01-07: Kiem tra bien Khuyen mai PERCENT (0 < x < 100), AMOUNT (> 0) va ngay ap dung")
    @CsvSource({
            "'Giam 15%', 'PERCENT', '15', '', '2026-12-01', '2026-12-31', true, ''",
            "'Bien duoi %', 'PERCENT', '0.01', '', '2026-12-10', '2026-12-10', true, ''",
            "'Bien tren %', 'PERCENT', '99.99', '', '2026-12-01', '2026-12-31', true, ''",
            "'Bien 0%', 'PERCENT', '0', '', '2026-12-01', '2026-12-31', false, 'Phần trăm giảm phải lớn hơn 0 và nhỏ hơn 100.'",
            "'Bien 100%', 'PERCENT', '100', '', '2026-12-01', '2026-12-31', false, 'Phần trăm giảm phải lớn hơn 0 và nhỏ hơn 100.'",
            "'Am %', 'PERCENT', '-5', '', '2026-12-01', '2026-12-31', false, 'Phần trăm giảm phải lớn hơn 0 và nhỏ hơn 100.'",
            "'Giam tien 20k', 'AMOUNT', '', '20000', '2026-12-01', '2026-12-31', true, ''",
            "'Bien 1 dong', 'AMOUNT', '', '1', '2026-12-01', '2026-12-31', true, ''",
            "'Tien 0', 'AMOUNT', '', '0', '2026-12-01', '2026-12-31', false, 'Số tiền giảm phải lớn hơn 0.'",
            "'', 'PERCENT', '10', '', '2026-12-01', '2026-12-31', false, 'Tên khuyến mãi không được để trống!'",
            "'Sai kieu', 'INVALID', '10', '', '2026-12-01', '2026-12-31', false, 'Vui lòng chọn kiểu giảm giá.'",
            "'Sai ngay', 'PERCENT', '10', '', '2026-12-10', '2026-12-09', false, 'Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu!'"
    })
    public void testPromotionBoundaries(String tenKM, String loaiGiam, String phanTram, String soTien,
                                        String ngayBatDau, String ngayKetThuc,
                                        boolean expectedValid, String expectedError) {
        if (expectedValid) {
            assertDoesNotThrow(() -> CafeBusinessValidator.validatePromotion(
                    tenKM, loaiGiam, phanTram, soTien, ngayBatDau, ngayKetThuc));
        } else {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> CafeBusinessValidator.validatePromotion(
                            tenKM, loaiGiam, phanTram, soTien, ngayBatDau, ngayKetThuc));
            assertEquals(expectedError, ex.getMessage());
        }
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_NV_01-04: Kiem tra bien tuoi nhan vien >= 18 va dinh dang ngay/luong")
    public void testEmployeeAgeAndFormatValidation() {
        LocalDate referenceToday = LocalDate.of(2026, 12, 8);

        // Dung 18 tuoi -> hop le
        assertDoesNotThrow(() -> CafeBusinessValidator.validateEmployee(
                "Nguyen Van B", "2008-12-08", "7500000", referenceToday));

        // Thieu 1 ngay de du 18 tuoi -> loi
        IllegalArgumentException underageEx = assertThrows(IllegalArgumentException.class, () ->
                CafeBusinessValidator.validateEmployee("Tran Thi C", "2008-12-09", "7500000", referenceToday));
        assertEquals("Nhân viên phải đủ 18 tuổi trở lên!", underageEx.getMessage());

        // Sai dinh dang ngay -> DateTimeParseException
        assertThrows(DateTimeParseException.class, () ->
                CafeBusinessValidator.validateEmployee("Le D", "31/02/2000", "7000000", referenceToday));

        // Luong khong phai so -> NumberFormatException
        assertThrows(NumberFormatException.class, () ->
                CafeBusinessValidator.validateEmployee("Le D", "2000-01-01", "bay-trieu", referenceToday));
    }

    @ParameterizedTest
    @Tag("regression")
    @DisplayName("TC_TK_02: Anh xa vai tro tu dong theo chuc vu nhan vien")
    @CsvSource({
            "'Quản lý', 'Admin'",
            "'Manager', 'Admin'",
            "'Giao hàng', 'GiaoHang'",
            "'Shipper', 'GiaoHang'",
            "'Pha chế', 'NhanVien'",
            "'', 'NhanVien'"
    })
    public void testResolveAccountRoleFromJobTitle(String chucVu, String expectedRole) {
        assertEquals(expectedRole, CafeBusinessValidator.resolveRoleFromJobTitle(chucVu));
    }

    @ParameterizedTest
    @Tag("smoke")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    @DisplayName("TC_HD_01-02: Kiem tra may trang thai don hang OrderStatusUtils.canTransition")
    @CsvSource({
            "'CHO_NHAN', 'DANG_LAM', true",
            "'DANG_LAM', 'DANG_GIAO', true",
            "'DANG_GIAO', 'HOAN_THANH', true",
            "'CHO_NHAN', 'DA_HUY', true",
            "'DANG_GIAO', 'DANG_LAM', false",
            "'HOAN_THANH', 'DANG_LAM', false",
            "'HOAN_THANH', 'DA_HUY', false",
            "'DA_HUY', 'CHO_NHAN', false",
            "'DANG_LAM', '', false"
    })
    public void testOrderStatusTransitions(String currentStatus, String nextStatus, boolean expectedAllowed) {
        assertEquals(expectedAllowed, OrderStatusUtils.canTransition(currentStatus, nextStatus));
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_HD_04: Tinh thanh tien hoa don khong am khi giam gia vuot tong tien")
    public void testInvoiceTotalCalculation() {
        assertEquals(new BigDecimal("80000"),
                CafeBusinessValidator.computeInvoiceTotal(new BigDecimal("100000"), new BigDecimal("20000")));
        assertEquals(BigDecimal.ZERO,
                CafeBusinessValidator.computeInvoiceTotal(new BigDecimal("50000"), new BigDecimal("70000")));
    }
}
