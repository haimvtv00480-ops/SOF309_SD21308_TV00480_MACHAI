package com.poly.sof309.validation;

import utils.RoleUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Pure business validation rules extracted from QuanLyCafe CRUD servlets
 * (SanPhamServlet, FileUtil, KhuyenMaiServlet, NhanVienServlet, HoaDonServlet).
 */
public final class CafeBusinessValidator {

    public static final int LOW_STOCK_THRESHOLD = 10;

    private CafeBusinessValidator() {
    }

    public static void validateProduct(String tenSP, String donGiaStr, String soLuongTonStr) {
        if (isBlank(tenSP)) {
            throw new IllegalArgumentException("Tên sản phẩm không được để trống!");
        }
        BigDecimal donGia = isBlank(donGiaStr) ? BigDecimal.ZERO : new BigDecimal(donGiaStr.trim());
        int soLuongTon = isBlank(soLuongTonStr) ? 0 : Integer.parseInt(soLuongTonStr.trim());

        if (donGia.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Đơn giá không được nhỏ hơn 0!");
        }
        if (soLuongTon < 0) {
            throw new IllegalArgumentException("Số lượng tồn không được nhỏ hơn 0!");
        }
    }

    public static boolean isLowStock(int soLuongTon) {
        return soLuongTon <= LOW_STOCK_THRESHOLD;
    }

    public static boolean shouldRecordPriceHistory(BigDecimal oldPrice, BigDecimal newPrice) {
        BigDecimal oldVal = oldPrice != null ? oldPrice : BigDecimal.ZERO;
        BigDecimal newVal = newPrice != null ? newPrice : BigDecimal.ZERO;
        return oldVal.compareTo(newVal) != 0;
    }

    public static void validateProductImageFilename(String filename) {
        if (isBlank(filename)) {
            return;
        }
        String clean = filename.trim();
        int dot = clean.lastIndexOf('.');
        String ext = dot >= 0 ? clean.substring(dot).toLowerCase(Locale.ROOT) : "";
        if (!ext.matches("\\.(png|jpg|jpeg|webp|gif)")) {
            throw new IllegalArgumentException("Ảnh sản phẩm chỉ hỗ trợ PNG, JPG, JPEG, WEBP hoặc GIF.");
        }
    }

    public static void validateProductDeletion(boolean hasUsageHistory) {
        if (hasUsageHistory) {
            throw new IllegalStateException(
                    "Không thể xóa sản phẩm đã có lịch sử bán, chi tiết đơn hàng hoặc lịch sử giá.");
        }
    }

    public static boolean canToggleProductSale(String role) {
        return "ADMIN".equals(RoleUtils.normalize(role));
    }

    public static void validatePromotion(String tenKM, String loaiGiamGia, String phanTramStr,
                                         String soTienStr, String ngayBatDauStr, String ngayKetThucStr) {
        if (isBlank(tenKM)) {
            throw new IllegalArgumentException("Tên khuyến mãi không được để trống!");
        }
        String type = normalizeDiscountType(loaiGiamGia);
        if (type == null) {
            throw new IllegalArgumentException("Vui lòng chọn kiểu giảm giá.");
        }
        if ("AMOUNT".equals(type)) {
            BigDecimal amount = isBlank(soTienStr) ? BigDecimal.ZERO : new BigDecimal(soTienStr.trim());
            if (amount.signum() <= 0) {
                throw new IllegalArgumentException("Số tiền giảm phải lớn hơn 0.");
            }
        } else {
            Double percent = isBlank(phanTramStr) ? null : Double.parseDouble(phanTramStr.trim());
            if (percent == null || percent <= 0 || percent >= 100) {
                throw new IllegalArgumentException("Phần trăm giảm phải lớn hơn 0 và nhỏ hơn 100.");
            }
        }
        LocalDate startDate = isBlank(ngayBatDauStr) ? null : LocalDate.parse(ngayBatDauStr.trim());
        LocalDate endDate = isBlank(ngayKetThucStr) ? null : LocalDate.parse(ngayKetThucStr.trim());
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu!");
        }
    }

    public static void validateEmployee(String hoTen, String ngaySinhStr, String luongStr, LocalDate today) {
        if (isBlank(hoTen)) {
            throw new IllegalArgumentException("Họ tên không được để trống!");
        }
        if (isBlank(ngaySinhStr)) {
            throw new IllegalArgumentException("Ngày sinh không được để trống!");
        }
        LocalDate birthDate = LocalDate.parse(ngaySinhStr.trim());
        if (birthDate.isAfter(today.minusYears(18))) {
            throw new IllegalArgumentException("Nhân viên phải đủ 18 tuổi trở lên!");
        }
        if (!isBlank(luongStr)) {
            new BigDecimal(luongStr.trim());
        }
    }

    public static String resolveRoleFromJobTitle(String chucVu) {
        if (isBlank(chucVu)) {
            return "NhanVien";
        }
        if (RoleUtils.isManagerRole(chucVu)) {
            return "Admin";
        }
        if (RoleUtils.isDeliveryRole(chucVu)) {
            return "GiaoHang";
        }
        return "NhanVien";
    }

    public static BigDecimal computeInvoiceTotal(BigDecimal tongTien, BigDecimal giamGia) {
        BigDecimal gross = tongTien != null ? tongTien : BigDecimal.ZERO;
        BigDecimal discount = giamGia != null ? giamGia : BigDecimal.ZERO;
        BigDecimal net = gross.subtract(discount);
        return net.signum() < 0 ? BigDecimal.ZERO : net;
    }

    private static String normalizeDiscountType(String value) {
        if (isBlank(value)) {
            return null;
        }
        String normalized = value.trim().replace(" ", "").replace("-", "").replace("_", "").toUpperCase(Locale.ROOT);
        if ("PERCENT".equals(normalized) || "PHANTRAM".equals(normalized)) {
            return "PERCENT";
        }
        if ("AMOUNT".equals(normalized) || "SOTIEN".equals(normalized) || "MONEY".equals(normalized)) {
            return "AMOUNT";
        }
        return null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
