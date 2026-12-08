package utils;

import entity.ChiTietGioHang;
import entity.ChiTietHoaDon;
import entity.DatHang;
import entity.DoanhThu;
import entity.GioHang;
import entity.HoaDon;
import entity.KhachHang;
import entity.SanPham;
import entity.Size;
import dao.HoaDonDAO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OrderPersistenceService {

    private static final int MAX_ID_ATTEMPTS = 1000;
    private static final Pattern OBJECT_PATTERN = Pattern.compile("\\{([^{}]*)}");
    private static final Pattern FIELD_PATTERN = Pattern.compile("\"([^\"]+)\"\\s*:\\s*(\"(?:\\\\.|[^\"])*\"|-?\\d+(?:\\.\\d+)?|true|false|null)");
    private final HoaDonDAO hoaDonDAO = new HoaDonDAO();

    public synchronized PersistedOrder persistPaidOrder(PaymentSessionStore.PaymentSession session, String source) {
        if (session == null || trimToNull(session.getMaKH()) == null) {
            return PersistedOrder.empty();
        }

        List<CartItem> items = parseCartItems(session.getCartJson());
        if (items.isEmpty()) {
            return PersistedOrder.empty();
        }

        EntityManager em = JPAUtil.EMF.createEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();

            String maKH = trimToNull(session.getMaKH());
            KhachHang khachHang = em.find(KhachHang.class, maKH);
            if (khachHang == null) {
                throw new IllegalStateException("Khách hàng không tồn tại.");
            }
            Timestamp now = new Timestamp(System.currentTimeMillis());
            BigDecimal originalTotal = calculateSubtotal(items);
            BigDecimal discountAmount = normalizeMoney(session.getDiscountAmount());
            if (discountAmount.compareTo(originalTotal) > 0) {
                throw new IllegalStateException("Số tiền giảm giá lớn hơn giá trị đơn hàng.");
            }
            BigDecimal finalTotal = originalTotal.subtract(discountAmount);
            boolean deliveryOrder = isDeliveryOrder(session.getDeliveryMethod());

            if (finalTotal.signum() <= 0) {
                throw new IllegalStateException("Tổng thanh toán không hợp lệ.");
            }
            if (session.getAmount() == null || session.getAmount().compareTo(finalTotal) != 0) {
                throw new IllegalStateException("Tổng tiền đơn hàng không khớp với giao dịch thanh toán.");
            }

            String maGioHang = trimToNull(session.getMaGioHang());
            String maDatHang = trimToNull(session.getMaDatHang());
            String maHD = trimToNull(session.getMaHD());
            boolean hasReservedIds = maGioHang != null && maDatHang != null && maHD != null;
            if ((maGioHang != null || maDatHang != null || maHD != null) && !hasReservedIds) {
                throw new IllegalStateException("Phiên thanh toán có mã đơn chưa hoàn chỉnh.");
            }

            if (hasReservedIds) {
                GioHang savedCart = em.find(GioHang.class, maGioHang);
                DatHang savedOrder = em.find(DatHang.class, maDatHang);
                HoaDon savedInvoice = em.find(HoaDon.class, maHD);
                if (savedCart != null && savedOrder != null && savedInvoice != null) {
                    if (!maKH.equalsIgnoreCase(trimToNull(savedOrder.getMaKH()))
                            || !maKH.equalsIgnoreCase(trimToNull(savedInvoice.getMaKH()))
                            || savedOrder.getTongTien() == null || savedOrder.getTongTien().compareTo(finalTotal) != 0
                            || savedInvoice.getThanhTien() == null || savedInvoice.getThanhTien().compareTo(finalTotal) != 0) {
                        throw new IllegalStateException("Mã đơn đã được dùng cho một giao dịch khác.");
                    }
                    tx.commit();
                    return new PersistedOrder(maGioHang, maDatHang, maHD, true);
                }
                if (savedCart != null || savedOrder != null || savedInvoice != null) {
                    throw new IllegalStateException("Dữ liệu đơn đã lưu chưa đầy đủ; cần kiểm tra giao dịch này.");
                }
            } else {
                maGioHang = nextId(em, GioHang.class, "GH");
                maDatHang = nextId(em, DatHang.class, "DH");
                maHD = hoaDonDAO.generateNextMaHD();
                session.reservePersistedOrderIds(maGioHang, maDatHang, maHD);
            }

            GioHang gioHang = new GioHang();
            gioHang.setMaGioHang(maGioHang);
            gioHang.setMaKH(maKH);
            gioHang.setNgayTao(now);
            em.persist(gioHang);

            DatHang datHang = new DatHang();
            datHang.setMaDatHang(maDatHang);
            datHang.setMaKH(maKH);
            datHang.setMaNV(null);
            datHang.setMaNVGiaoHang(null);
            datHang.setDaNhanGiaoHang(Boolean.FALSE);
            datHang.setNgayDat(now);
            datHang.setTrangThai("CHO_NHAN");
            datHang.setSoDienThoai(khachHang != null ? trimToNull(khachHang.getSdt()) : null);
            datHang.setDiaChiGiaoHang(deliveryOrder ? resolveDeliveryAddress(session, khachHang) : null);
            datHang.setTongTien(finalTotal);
            em.persist(datHang);

            HoaDon hoaDon = new HoaDon();
            hoaDon.setMaHD(maHD);
            hoaDon.setMaKH(maKH);
            hoaDon.setMaNV(null);
            hoaDon.setMaNVGiaoHang(null);
            hoaDon.setDaNhanGiaoHang(Boolean.FALSE);
            hoaDon.setMaDatHang(maDatHang);
            hoaDon.setNgayLap(now);
            hoaDon.setMaKM(trimToNull(session.getPromotionCode()));
            hoaDon.setTongTien(originalTotal);
            hoaDon.setGiamGia(discountAmount);
            hoaDon.setThanhTien(finalTotal);
            hoaDon.setSoDienThoai(khachHang != null ? trimToNull(khachHang.getSdt()) : null);
            hoaDon.setDiaChiGiaoHang(deliveryOrder ? resolveDeliveryAddress(session, khachHang) : null);
            hoaDon.setTrangThai("CHO_NHAN");
            em.persist(hoaDon);

            for (CartItem item : items) {
                if (item.qty <= 0) {
                    throw new IllegalStateException("Số lượng sản phẩm không hợp lệ.");
                }

                SanPham product = em.find(SanPham.class, item.maSP, LockModeType.PESSIMISTIC_WRITE);
                if (product == null) {
                    throw new IllegalStateException("Sản phẩm " + item.maSP + " không tồn tại.");
                }

                Integer stock = product.getSoLuongTon();
                if (stock != null) {
                    if (stock < item.qty) {
                        throw new IllegalStateException("Sản phẩm " + product.getTenSP() + " không đủ tồn kho.");
                    }
                    product.setSoLuongTon(stock - item.qty);
                }

                Size size = em.find(Size.class, item.size);
                if (size == null) {
                    throw new IllegalStateException("Size " + item.size + " không tồn tại.");
                }

                if (item.price == null || item.price.signum() <= 0) {
                    throw new IllegalStateException("Đơn giá sản phẩm không hợp lệ.");
                }

                BigDecimal lineTotal = item.price.multiply(BigDecimal.valueOf(item.qty));

                ChiTietGioHang chiTietGioHang = new ChiTietGioHang();
                chiTietGioHang.setMaGioHang(maGioHang);
                chiTietGioHang.setMaDatHang(maDatHang);
                chiTietGioHang.setMaSP(item.maSP);
                chiTietGioHang.setMaSize(item.size);
                chiTietGioHang.setSoLuong(item.qty);
                chiTietGioHang.setDonGia(item.price);
                em.persist(chiTietGioHang);

                ChiTietHoaDon chiTietHoaDon = new ChiTietHoaDon();
                chiTietHoaDon.setMaHD(maHD);
                chiTietHoaDon.setMaSP(item.maSP);
                chiTietHoaDon.setMaSize(item.size);
                chiTietHoaDon.setSoLuong(item.qty);
                chiTietHoaDon.setDonGia(item.price);
                chiTietHoaDon.setThanhTien(lineTotal);
                em.persist(chiTietHoaDon);
            }

            DoanhThu doanhThu = new DoanhThu();
            doanhThu.setMaDT(nextId(em, DoanhThu.class, "DT"));
            doanhThu.setMaHD(maHD);
            doanhThu.setNgay(LocalDate.now());
            doanhThu.setDoanhThu(finalTotal);
            doanhThu.setChiPhi(BigDecimal.ZERO);
            em.persist(doanhThu);

            tx.commit();
            return new PersistedOrder(maGioHang, maDatHang, maHD, true);
        } catch (RuntimeException ex) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw ex;
        } finally {
            em.close();
        }
    }

    public static BigDecimal calculateCartSubtotal(String cartJson) {
        return quoteCart(cartJson).getSubtotal();
    }

    public static CartQuote quoteCart(String cartJson) {
        return new OrderPersistenceService().buildCartQuote(cartJson);
    }

    private CartQuote buildCartQuote(String cartJson) {
        List<CartItem> items = parseCartItems(cartJson);
        if (items.isEmpty()) {
            throw new IllegalArgumentException("Giỏ hàng không có sản phẩm hợp lệ.");
        }

        EntityManager em = JPAUtil.EMF.createEntityManager();
        try {
            Map<String, Long> requestedByProduct = new HashMap<>();
            for (CartItem item : items) {
                SanPham product = em.find(SanPham.class, item.maSP);
                if (product == null) {
                    throw new IllegalArgumentException("Sản phẩm " + item.maSP + " không còn tồn tại.");
                }
                if (!ProductAvailabilityStore.isActive(item.maSP)) {
                    throw new IllegalArgumentException("Sản phẩm " + product.getTenSP() + " hiện đã ngừng bán.");
                }
                if (em.find(Size.class, item.size) == null) {
                    throw new IllegalArgumentException("Size " + item.size + " không hợp lệ.");
                }

                BigDecimal databasePrice = normalizeMoney(product.getDonGia());
                if (databasePrice.signum() <= 0) {
                    throw new IllegalArgumentException("Sản phẩm " + product.getTenSP() + " chưa có giá hợp lệ.");
                }
                item.name = product.getTenSP();
                item.price = databasePrice;
                requestedByProduct.merge(item.maSP, (long) item.qty, Long::sum);
            }

            for (Map.Entry<String, Long> entry : requestedByProduct.entrySet()) {
                SanPham product = em.find(SanPham.class, entry.getKey());
                Integer available = product != null ? product.getSoLuongTon() : null;
                if (available != null && available.longValue() < entry.getValue()) {
                    throw new IllegalArgumentException("Sản phẩm " + product.getTenSP() + " không đủ tồn kho.");
                }
            }

            return new CartQuote(calculateSubtotal(items), serializeCartItems(items));
        } finally {
            em.close();
        }
    }

    private String serializeCartItems(List<CartItem> items) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            CartItem item = items.get(i);
            if (i > 0) {
                json.append(',');
            }
            json.append("{\"maSP\":\"").append(item.maSP)
                    .append("\",\"name\":\"").append(escapeJson(item.name))
                    .append("\",\"size\":\"").append(item.size)
                    .append("\",\"qty\":").append(item.qty)
                    .append(",\"price\":").append(item.price.toPlainString())
                    .append('}');
        }
        return json.append(']').toString();
    }

    private String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder escaped = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"': escaped.append("\\\""); break;
                case '\\': escaped.append("\\\\"); break;
                case '\b': escaped.append("\\b"); break;
                case '\f': escaped.append("\\f"); break;
                case '\n': escaped.append("\\n"); break;
                case '\r': escaped.append("\\r"); break;
                case '\t': escaped.append("\\t"); break;
                default:
                    if (ch < 0x20) {
                        escaped.append(String.format(Locale.ROOT, "\\u%04x", (int) ch));
                    } else {
                        escaped.append(ch);
                    }
                    break;
            }
        }
        return escaped.toString();
    }

    private BigDecimal calculateSubtotal(List<CartItem> items) {
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : items) {
            total = total.add(item.price.multiply(BigDecimal.valueOf(item.qty)));
        }
        return normalizeMoney(total);
    }

    private BigDecimal normalizeMoney(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return amount.setScale(0, RoundingMode.HALF_UP);
    }

    private String nextId(EntityManager em, Class<?> entityClass, String prefix) {
        long seed = Math.abs(System.currentTimeMillis() % 100_000_000L);
        for (int attempt = 0; attempt < MAX_ID_ATTEMPTS; attempt++) {
            String id = prefix + String.format(Locale.ROOT, "%08d", (seed + attempt) % 100_000_000L);
            if (em.find(entityClass, id) == null) {
                return id;
            }
        }
        throw new IllegalStateException("Không tạo được mã mới cho " + prefix);
    }

    private List<CartItem> parseCartItems(String cartJson) {
        List<CartItem> items = new ArrayList<>();
        String json = trimToNull(cartJson);
        if (json == null) {
            return items;
        }

        Matcher objectMatcher = OBJECT_PATTERN.matcher(json);
        while (objectMatcher.find()) {
            String objectBody = objectMatcher.group(1);
            CartItem item = new CartItem();

            Matcher fieldMatcher = FIELD_PATTERN.matcher(objectBody);
            while (fieldMatcher.find()) {
                String key = fieldMatcher.group(1);
                String value = parseJsonValue(fieldMatcher.group(2));

                if ("maSP".equals(key)) {
                    item.maSP = normalizeProductId(value);
                } else if ("name".equals(key)) {
                    item.name = trimToNull(value);
                } else if ("size".equals(key)) {
                    item.size = normalizeSize(value);
                    if (item.size == null && trimToNull(value) != null) {
                        throw new IllegalArgumentException("Size sản phẩm không hợp lệ.");
                    }
                } else if ("qty".equals(key)) {
                    item.qty = parseInt(value, 0);
                } else if ("price".equals(key)) {
                    item.price = parseMoney(value);
                }
            }

            if (item.maSP == null) {
                throw new IllegalArgumentException("Mã sản phẩm trong giỏ hàng không hợp lệ.");
            }
            if (item.size == null) {
                item.size = "M";
            }
            if (item.qty <= 0) {
                throw new IllegalArgumentException("Số lượng sản phẩm phải lớn hơn 0.");
            }
            if (item.price == null || item.price.signum() < 0) {
                item.price = BigDecimal.ZERO;
            }

            if (item.maSP != null) {
                items.add(item);
            }
        }

        return items;
    }

    private String parseJsonValue(String rawValue) {
        if (rawValue == null || "null".equals(rawValue)) {
            return null;
        }
        if (!rawValue.startsWith("\"")) {
            return rawValue;
        }

        String value = rawValue.substring(1, rawValue.length() - 1);
        return value
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\/", "/")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t");
    }

    private String normalizeProductId(String value) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            return null;
        }
        String upper = trimmed.toUpperCase(Locale.ROOT);
        return upper.matches("SP\\d{2,8}") ? upper : null;
    }

    private String normalizeSize(String value) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            return null;
        }
        String upper = trimmed.toUpperCase(Locale.ROOT);
        return ("S".equals(upper) || "M".equals(upper) || "L".equals(upper)) ? upper : null;
    }

    private boolean isDeliveryOrder(String deliveryMethod) {
        String normalized = normalizeDeliveryMethod(deliveryMethod);
        return "GIAO_HANG".equals(normalized) || "DELIVERY".equals(normalized);
    }

    private String normalizeDeliveryMethod(String deliveryMethod) {
        String trimmed = trimToNull(deliveryMethod);
        if (trimmed == null) {
            return "TAI_QUAN";
        }

        String normalized = trimmed.replace(" ", "").replace("-", "_").toUpperCase(Locale.ROOT);
        if ("GIAO_HANG".equals(normalized) || "DELIVERY".equals(normalized)) {
            return "GIAO_HANG";
        }

        return "TAI_QUAN";
    }

    private String resolveDeliveryAddress(PaymentSessionStore.PaymentSession session, KhachHang khachHang) {
        String fromSession = trimToNull(session != null ? session.getDeliveryAddress() : null);
        if (fromSession != null) {
            return fromSession;
        }

        return khachHang != null ? trimToNull(khachHang.getDiaChi()) : null;
    }

    private BigDecimal parseMoney(String value) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            return BigDecimal.ZERO;
        }
        try {
            String digitsOnly = trimmed.replaceAll("[^\\d]", "");
            if (digitsOnly.isEmpty()) {
                return BigDecimal.ZERO;
            }
            return new BigDecimal(digitsOnly);
        } catch (NumberFormatException ex) {
            return BigDecimal.ZERO;
        }
    }

    private int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static final class CartQuote {
        private final BigDecimal subtotal;
        private final String cartJson;

        private CartQuote(BigDecimal subtotal, String cartJson) {
            this.subtotal = subtotal;
            this.cartJson = cartJson;
        }

        public BigDecimal getSubtotal() {
            return subtotal;
        }

        public String getCartJson() {
            return cartJson;
        }
    }

    public static final class PersistedOrder {
        private final String maGioHang;
        private final String maDatHang;
        private final String maHD;
        private final boolean saved;

        private PersistedOrder(String maGioHang, String maDatHang, String maHD, boolean saved) {
            this.maGioHang = maGioHang;
            this.maDatHang = maDatHang;
            this.maHD = maHD;
            this.saved = saved;
        }

        private static PersistedOrder empty() {
            return new PersistedOrder(null, null, null, false);
        }

        public String getMaGioHang() {
            return maGioHang;
        }

        public String getMaDatHang() {
            return maDatHang;
        }

        public String getMaHD() {
            return maHD;
        }

        public boolean isSaved() {
            return saved;
        }
    }

    private static final class CartItem {
        private String maSP;
        private String name;
        private String size;
        private int qty;
        private BigDecimal price;
    }
}
