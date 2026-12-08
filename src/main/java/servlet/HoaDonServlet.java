package servlet;

import dao.DatHangDAO;
import dao.DoanhThuDAO;
import dao.KhachHangDAO;
import dao.KhuyenMaiDAO;
import dao.HoaDonDAO;
import dao.NhanVienDAO;
import dao.TaiKhoanDAO;
import entity.DatHang;
import entity.HoaDon;
import entity.NhanVien;
import entity.TaiKhoan;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import utils.OrderStatusUtils;
import utils.RoleUtils;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

@WebServlet("/hoadon")
public class HoaDonServlet extends HttpServlet {

    private static final Logger WORKFLOW_LOGGER = Logger.getLogger(HoaDonServlet.class.getName());

    private final HoaDonDAO dao = new HoaDonDAO();
    private final DatHangDAO datHangDAO = new DatHangDAO();
    private final KhachHangDAO khachHangDAO = new KhachHangDAO();
    private final KhuyenMaiDAO khuyenMaiDAO = new KhuyenMaiDAO();
    private final DoanhThuDAO doanhThuDAO = new DoanhThuDAO();
    private final NhanVienDAO nhanVienDAO = new NhanVienDAO();
    private final TaiKhoanDAO taiKhoanDAO = new TaiKhoanDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String action = request.getParameter("action");

        if (action == null || action.trim().isEmpty()) {
            listHoaDon(request, response);
            return;
        }

        switch (action) {
            case "add":
                showAddForm(request, response);
                break;
            case "edit":
                showEditForm(request, response);
                break;
            case "delete":
                deleteHoaDon(request, response);
                break;
            default:
                listHoaDon(request, response);
                break;
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");

        if ("create".equals(action)) {
            insertHoaDon(request, response);
        } else if ("update".equals(action)) {
            updateHoaDon(request, response);
        } else if ("claim".equals(action) || "complete".equals(action) || "reassign-delivery".equals(action)) {
            processWorkflowAction(request, response, action);
        } else {
            response.sendRedirect(request.getContextPath() + "/hoadon");
        }
    }

    // =========================
    // DANH SÁCH
    // =========================
    private void listHoaDon(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        TaiKhoan currentUser = resolveCurrentUser(request);
        HttpSession session = request.getSession(false);
        String currentMaNV = resolveCurrentMaNV(currentUser, session);
        boolean managerView = currentUser != null && RoleUtils.isManagerRole(currentUser.getVaiTro());
        boolean deliveryView = currentUser != null && RoleUtils.isDeliveryRole(currentUser.getVaiTro());
        boolean employeeWorkView = !managerView && (deliveryView || (currentUser != null && RoleUtils.isEmployeeRole(currentUser.getVaiTro())));
        List<HoaDon> dsHoaDon = resolveVisibleHoaDonList(currentUser, currentMaNV);
        request.setAttribute("dsHoaDon", dsHoaDon);
        request.setAttribute("lockedHoaDonMap", buildLockedMap(dao.findCompletedMaHDs()));
        request.setAttribute("canManageHoaDon", canManageHoaDon(currentUser, session));
        request.setAttribute("employeeWorkView", employeeWorkView);
        request.setAttribute("deliveryView", deliveryView);
        request.setAttribute("currentEmployeeCode", currentMaNV);
        List<NhanVien> deliveryEmployees = nhanVienDAO.findDeliveryEmployees();
        request.setAttribute("deliveryEmployees", deliveryEmployees);
        request.setAttribute("recommendedDeliveryMaNV", resolveDailyPrimaryDeliveryEmployee(deliveryEmployees));
        request.getRequestDispatcher("/views/hoadon/list.jsp").forward(request, response);
    }

    private String resolveDailyPrimaryDeliveryEmployee(List<NhanVien> deliveryEmployees) {
        if (deliveryEmployees == null || deliveryEmployees.isEmpty()) {
            return null;
        }

        java.util.Set<String> availableCodes = new java.util.HashSet<>();
        for (NhanVien employee : deliveryEmployees) {
            if (employee != null && trimToNull(employee.getMaNV()) != null) {
                availableCodes.add(trimToNull(employee.getMaNV()).toUpperCase(java.util.Locale.ROOT));
            }
        }

        LocalDate today = LocalDate.now(ZoneId.of("Asia/Bangkok"));
        HoaDon latestAssignedToday = null;
        for (HoaDon invoice : dao.findAll()) {
            if (invoice == null || !hasText(invoice.getDiaChiGiaoHang()) || invoice.getNgayLap() == null) {
                continue;
            }

            String courierCode = trimToNull(invoice.getMaNVGiaoHang());
            if (courierCode == null || !availableCodes.contains(courierCode.toUpperCase(java.util.Locale.ROOT))
                    || !today.equals(invoice.getNgayLap().toLocalDateTime().toLocalDate())) {
                continue;
            }

            if (latestAssignedToday == null || invoice.getNgayLap().after(latestAssignedToday.getNgayLap())) {
                latestAssignedToday = invoice;
            }
        }

        return latestAssignedToday != null ? trimToNull(latestAssignedToday.getMaNVGiaoHang()) : null;
    }

    // =========================
    // FORM THÊM
    // =========================
    private void showAddForm(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        TaiKhoan currentUser = resolveCurrentUser(request);
        HttpSession session = request.getSession(false);
        if (!canManageHoaDon(currentUser, session)) {
            forwardHoaDonListWithError(request, response, "Bạn không có quyền thêm hóa đơn.");
            return;
        }
        String defaultMaDatHang = trimToNull(request.getParameter("maDatHang"));
        request.setAttribute("defaultMaDatHang", defaultMaDatHang);
        request.setAttribute("nextMaHD", dao.generateNextMaHD());
        request.setAttribute("defaultMaNV", resolveInvoiceEmployeeCode(currentUser, session, defaultMaDatHang, request.getParameter("maNV")));
        request.getRequestDispatcher("/views/hoadon/form.jsp").forward(request, response);
    }

    // =========================
    // FORM SỬA
    // =========================
    private void showEditForm(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String maHD = request.getParameter("id");

        if (maHD == null || maHD.trim().isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/hoadon");
            return;
        }

        HoaDon hoaDon = dao.findById(maHD.trim());

        if (hoaDon == null) {
            response.sendRedirect(request.getContextPath() + "/hoadon");
            return;
        }

        TaiKhoan currentUser = resolveCurrentUser(request);
        HttpSession session = request.getSession(false);
        if (!canManageHoaDon(currentUser, session)) {
            forwardHoaDonListWithError(request, response, "Bạn không có quyền sửa hóa đơn.");
            return;
        }
        if (!canManageHoaDon(hoaDon, currentUser, session)) {
            forwardHoaDonListWithError(request, response, "Bạn chỉ được thao tác trên hóa đơn của mình.");
            return;
        }

        if (isLocked(hoaDon)) {
            forwardHoaDonListWithError(request, response, "Hóa đơn đã thanh toán nên không thể chỉnh sửa.");
            return;
        }

        request.setAttribute("hoaDon", hoaDon);
        request.getRequestDispatcher("/views/hoadon/form.jsp").forward(request, response);
    }

    // =========================
    // THÊM HÓA ĐƠN
    // =========================
    private void insertHoaDon(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        TaiKhoan currentUser = resolveCurrentUser(request);
        HttpSession session = request.getSession(false);
        String maHD = dao.generateNextMaHD();
        String maKH = request.getParameter("maKH");
        String maDatHang = trimToNull(request.getParameter("maDatHang"));
        String maNV = resolveInvoiceEmployeeCode(currentUser, session, maDatHang, request.getParameter("maNV"));
        String maKM = request.getParameter("maKM");
        String ngayLapStr = request.getParameter("ngayLap");
        String tongTienStr = request.getParameter("tongTien");
        String giamGiaStr = request.getParameter("giamGia");
        String thanhTienStr = request.getParameter("thanhTien");

        try {
            if (trimToNull(maKH) == null || !khachHangDAO.existsById(maKH.trim())) {
                request.setAttribute("error", "Mã khách hàng không tồn tại hoặc không được để trống!");
                prepareCreateFormDefaults(request, currentUser, session);
                request.getRequestDispatcher("/views/hoadon/form.jsp").forward(request, response);
                return;
            }

            if (maDatHang != null && datHangDAO.findById(maDatHang) == null) {
                request.setAttribute("error", "Mã đặt hàng không tồn tại!");
                prepareCreateFormDefaults(request, currentUser, session);
                request.getRequestDispatcher("/views/hoadon/form.jsp").forward(request, response);
                return;
            }

            if (maKM != null && !maKM.trim().isEmpty() && !khuyenMaiDAO.existsById(maKM.trim())) {
                request.setAttribute("error", "Mã khuyến mãi không tồn tại!");
                prepareCreateFormDefaults(request, currentUser, session);
                request.getRequestDispatcher("/views/hoadon/form.jsp").forward(request, response);
                return;
            }

            if (trimToNull(maNV) == null) {
                request.setAttribute("error", "Mã nhân viên không được để trống!");
                prepareCreateFormDefaults(request, currentUser, session);
                request.getRequestDispatcher("/views/hoadon/form.jsp").forward(request, response);
                return;
            }

            HoaDon hd = new HoaDon();
            hd.setMaHD(maHD);
            hd.setMaKH(maKH.trim());
            hd.setMaNV(trimToNull(maNV));
            hd.setMaNVGiaoHang(null);
            hd.setDaNhanGiaoHang(Boolean.FALSE);
            hd.setMaDatHang(maDatHang);
            hd.setMaKM(maKM != null && !maKM.trim().isEmpty() ? maKM.trim() : null);

            if (ngayLapStr != null && !ngayLapStr.trim().isEmpty()) {
                hd.setNgayLap(Timestamp.valueOf(ngayLapStr.trim().replace("T", " ") + ":00"));
            } else {
                hd.setNgayLap(new Timestamp(System.currentTimeMillis()));
            }

            BigDecimal tongTien = parseBigDecimalOrZero(tongTienStr);
            BigDecimal giamGia = parseBigDecimalOrZero(giamGiaStr);
            BigDecimal thanhTien = computeThanhTien(tongTien, giamGia, thanhTienStr);

            hd.setTongTien(tongTien);
            hd.setGiamGia(giamGia);
            hd.setThanhTien(thanhTien);
            hd.setSoDienThoai(null);
            hd.setDiaChiGiaoHang(null);
            hd.setTrangThai("CHO_NHAN");

            dao.create(hd);

            response.sendRedirect(request.getContextPath() + "/hoadon");

        } catch (Exception e) {
            request.setAttribute("error", "Lỗi khi thêm hóa đơn: " + e.getMessage());
            prepareCreateFormDefaults(request, currentUser, session);
            request.getRequestDispatcher("/views/hoadon/form.jsp").forward(request, response);
        }
    }

    // =========================
    // CẬP NHẬT HÓA ĐƠN
    // =========================
    private void updateHoaDon(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String maHD = request.getParameter("maHD");
        String maKH = request.getParameter("maKH");
        String maDatHang = trimToNull(request.getParameter("maDatHang"));
        String maKM = request.getParameter("maKM");
        String ngayLapStr = request.getParameter("ngayLap");
        String tongTienStr = request.getParameter("tongTien");
        String giamGiaStr = request.getParameter("giamGia");
        String thanhTienStr = request.getParameter("thanhTien");

        if (maHD == null || maHD.trim().isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/hoadon");
            return;
        }

        HoaDon hd = dao.findById(maHD.trim());

        if (hd == null) {
            response.sendRedirect(request.getContextPath() + "/hoadon");
            return;
        }

        TaiKhoan currentUser = resolveCurrentUser(request);
        HttpSession session = request.getSession(false);
        if (!canManageHoaDon(hd, currentUser, session)) {
            forwardHoaDonListWithError(request, response, "Bạn chỉ được thao tác trên hóa đơn của mình.");
            return;
        }

        if (isLocked(hd)) {
            forwardHoaDonListWithError(request, response, "Hóa đơn đã thanh toán nên không thể chỉnh sửa.");
            return;
        }

        try {
            if (trimToNull(maKH) == null || !khachHangDAO.existsById(maKH.trim())) {
                request.setAttribute("error", "Mã khách hàng không tồn tại hoặc không được để trống!");
                request.setAttribute("hoaDon", hd);
                request.getRequestDispatcher("/views/hoadon/form.jsp").forward(request, response);
                return;
            }

            if (maDatHang != null && datHangDAO.findById(maDatHang) == null) {
                request.setAttribute("error", "Mã đặt hàng không tồn tại!");
                request.setAttribute("hoaDon", hd);
                request.getRequestDispatcher("/views/hoadon/form.jsp").forward(request, response);
                return;
            }

            if (maKM != null && !maKM.trim().isEmpty() && !khuyenMaiDAO.existsById(maKM.trim())) {
                request.setAttribute("error", "Mã khuyến mãi không tồn tại!");
                request.setAttribute("hoaDon", hd);
                request.getRequestDispatcher("/views/hoadon/form.jsp").forward(request, response);
                return;
            }

            String maNV = trimToNull(hd.getMaNV());
            if (maNV == null) {
                maNV = resolveInvoiceEmployeeCode(currentUser, session, maDatHang != null ? maDatHang : hd.getMaDatHang(), request.getParameter("maNV"));
            }
            if (maNV == null) {
                request.setAttribute("error", "Mã nhân viên không được để trống!");
                request.setAttribute("hoaDon", hd);
                request.getRequestDispatcher("/views/hoadon/form.jsp").forward(request, response);
                return;
            }

            hd.setMaKH(maKH.trim());
            hd.setMaNV(maNV);
            hd.setMaDatHang(maDatHang != null ? maDatHang : hd.getMaDatHang());
            hd.setMaKM(maKM != null && !maKM.trim().isEmpty() ? maKM.trim() : null);

            if (ngayLapStr != null && !ngayLapStr.trim().isEmpty()) {
                hd.setNgayLap(Timestamp.valueOf(ngayLapStr.trim().replace("T", " ") + ":00"));
            }

            BigDecimal tongTien = parseBigDecimalOrZero(tongTienStr);
            BigDecimal giamGia = parseBigDecimalOrZero(giamGiaStr);
            hd.setTongTien(tongTien);
            hd.setGiamGia(giamGia);
            hd.setThanhTien(computeThanhTien(tongTien, giamGia, thanhTienStr));

            dao.update(hd);

            response.sendRedirect(request.getContextPath() + "/hoadon");

        } catch (Exception e) {
            request.setAttribute("error", "Lỗi khi cập nhật hóa đơn: " + e.getMessage());
            request.setAttribute("hoaDon", hd);
            request.getRequestDispatcher("/views/hoadon/form.jsp").forward(request, response);
        }
    }

    // =========================
    // XÓA HÓA ĐƠN
    // =========================
    private void deleteHoaDon(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String maHD = request.getParameter("id");

        if (maHD != null && !maHD.trim().isEmpty()) {
            HoaDon hoaDon = dao.findById(maHD.trim());
            TaiKhoan currentUser = resolveCurrentUser(request);
            HttpSession session = request.getSession(false);
            if (!canManageHoaDon(currentUser, session)) {
                forwardHoaDonListWithError(request, response, "Bạn không có quyền xóa hóa đơn.");
                return;
            }
            if (hoaDon != null && !canManageHoaDon(hoaDon, currentUser, session)) {
                forwardHoaDonListWithError(request, response, "Bạn chỉ được thao tác trên hóa đơn của mình.");
                return;
            }
            if (hoaDon != null && isLocked(hoaDon)) {
                forwardHoaDonListWithError(request, response, "Hóa đơn đã thanh toán nên không thể xóa.");
                return;
            }
            try {
                dao.delete(maHD.trim());
            } catch (RuntimeException e) {
                forwardHoaDonListWithError(request, response, "Không thể xóa hóa đơn: " + e.getMessage());
                return;
            }
        }

        response.sendRedirect(request.getContextPath() + "/hoadon");
    }

    private void processWorkflowAction(HttpServletRequest request, HttpServletResponse response, String action)
            throws ServletException, IOException {

        TaiKhoan currentUser = resolveCurrentUser(request);
        HttpSession session = request.getSession(false);
        String maHD = trimToNull(request.getParameter("id"));
        if (maHD == null) {
            response.sendRedirect(request.getContextPath() + "/hoadon");
            return;
        }

        HoaDon hoaDon = dao.findById(maHD);
        if (hoaDon == null) {
            response.sendRedirect(request.getContextPath() + "/hoadon");
            return;
        }

        boolean managerRole = currentUser != null && RoleUtils.isManagerRole(currentUser.getVaiTro());
        boolean employeeRole = currentUser != null && RoleUtils.isEmployeeRole(currentUser.getVaiTro());
        boolean deliveryRole = currentUser != null && RoleUtils.isDeliveryRole(currentUser.getVaiTro());
        String currentMaNV = resolveCurrentMaNV(currentUser, session);

        if (!employeeRole && !deliveryRole && !managerRole) {
            forwardHoaDonListWithError(request, response, "Bạn không có quyền xử lý hóa đơn.");
            return;
        }

        if (OrderStatusUtils.isCompleted(hoaDon.getTrangThai()) || OrderStatusUtils.isCancelled(hoaDon.getTrangThai())) {
            forwardHoaDonListWithError(request, response, "Hóa đơn này đã hoàn tất.");
            return;
        }

        if ("reassign-delivery".equalsIgnoreCase(action)) {
            if (!managerRole) {
                forwardHoaDonListWithError(request, response, "Chỉ quản lý mới được đổi shipper sau khi đã nhận hàng.");
                return;
            }
            try {
                handleManagerDeliveryReassignment(hoaDon, currentUser, request, response);
            } catch (RuntimeException ex) {
                forwardHoaDonListWithError(request, response,
                        ex.getMessage() != null ? ex.getMessage() : "Không thể đổi người giao hàng.");
            }
            return;
        }

        if (currentMaNV == null) {
            forwardHoaDonListWithError(request, response, "Tài khoản chưa có mã nhân viên.");
            return;
        }

        boolean deliveryOrder = hasText(hoaDon.getDiaChiGiaoHang());

        try {
            if (deliveryRole && !employeeRole && !managerRole) {
                handleDeliveryWorkflow(hoaDon, currentMaNV, action, request, response);
                return;
            }

            handleEmployeeWorkflow(hoaDon, currentMaNV, action, deliveryOrder, managerRole, request, response);
        } catch (RuntimeException ex) {
            forwardHoaDonListWithError(request, response, ex.getMessage() != null ? ex.getMessage() : "Không thể xử lý hóa đơn.");
        }
    }

    private void handleManagerDeliveryReassignment(HoaDon hoaDon, TaiKhoan currentUser,
                                                    HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!hasText(hoaDon.getDiaChiGiaoHang()) || !OrderStatusUtils.isDelivering(hoaDon.getTrangThai())
                || !Boolean.TRUE.equals(hoaDon.getDaNhanGiaoHang())) {
            forwardHoaDonListWithError(request, response, "Chỉ đổi shipper khi đơn giao hàng đang được giao.");
            return;
        }

        String newDeliveryMaNV = trimToNull(request.getParameter("deliveryMaNV"));
        String previousDeliveryMaNV = trimToNull(hoaDon.getMaNVGiaoHang());
        if (newDeliveryMaNV == null || newDeliveryMaNV.equalsIgnoreCase(previousDeliveryMaNV)) {
            forwardHoaDonListWithError(request, response, "Vui lòng chọn một shipper khác.");
            return;
        }

        boolean eligibleCourier = false;
        for (NhanVien employee : nhanVienDAO.findDeliveryEmployees()) {
            if (employee != null && newDeliveryMaNV.equalsIgnoreCase(trimToNull(employee.getMaNV()))) {
                eligibleCourier = true;
                break;
            }
        }
        if (!eligibleCourier) {
            forwardHoaDonListWithError(request, response, "Nhân viên giao hàng đã chọn không còn hoạt động hoặc không đúng vai trò.");
            return;
        }

        if (!commitWorkflowState(hoaDon, trimToNull(hoaDon.getMaNV()), newDeliveryMaNV,
                false, "DANG_GIAO", false)) {
            forwardHoaDonListWithError(request, response, "Đơn vừa được cập nhật bởi người khác. Vui lòng tải lại danh sách.");
            return;
        }

        String managerName = currentUser != null ? trimToNull(currentUser.getTenDangNhap()) : null;
        WORKFLOW_LOGGER.info("Manager " + (managerName != null ? managerName : "unknown")
                + " reassigned delivery order " + trimToNull(hoaDon.getMaDatHang())
                + " from " + previousDeliveryMaNV + " to " + newDeliveryMaNV);
        response.sendRedirect(request.getContextPath() + "/hoadon");
    }

    private void handleEmployeeWorkflow(HoaDon hoaDon, String currentMaNV, String action, boolean deliveryOrder,
                                        boolean managerRole, HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String normalizedAction = trimToNull(action);
        if (normalizedAction == null) {
            forwardHoaDonListWithError(request, response, "Hành động không hợp lệ.");
            return;
        }

        String assignedMaNV = trimToNull(hoaDon.getMaNV());
        if ("claim".equalsIgnoreCase(normalizedAction)) {
            if (!OrderStatusUtils.isPreparing(hoaDon.getTrangThai())) {
                forwardHoaDonListWithError(request, response, "Đơn chưa ở trạng thái chờ nhân viên nhận.");
                return;
            }

            if (assignedMaNV != null && !assignedMaNV.equalsIgnoreCase(currentMaNV) && !managerRole) {
                forwardHoaDonListWithError(request, response, "Hóa đơn này đã được nhân viên khác nhận.");
                return;
            }

            if (!commitWorkflowState(hoaDon, currentMaNV, trimToNull(hoaDon.getMaNVGiaoHang()),
                    Boolean.TRUE.equals(hoaDon.getDaNhanGiaoHang()), "DANG_LAM", false)) {
                forwardHoaDonListWithError(request, response, "Đơn vừa được cập nhật bởi người khác. Vui lòng tải lại danh sách.");
                return;
            }
            response.sendRedirect(request.getContextPath() + "/hoadon");
            return;
        }

        if (!"complete".equalsIgnoreCase(normalizedAction)) {
            forwardHoaDonListWithError(request, response, "Hành động không hợp lệ.");
            return;
        }

        if (assignedMaNV != null && !assignedMaNV.equalsIgnoreCase(currentMaNV) && !managerRole) {
            forwardHoaDonListWithError(request, response, "Hóa đơn này đang do nhân viên khác xử lý.");
            return;
        }

        if (assignedMaNV == null && !managerRole) {
            forwardHoaDonListWithError(request, response, "Bạn cần nhận đơn trước khi hoàn tất.");
            return;
        }

        if (assignedMaNV == null) {
            hoaDon.setMaNV(currentMaNV);
        }

        if (deliveryOrder) {
            boolean firstAssignment = OrderStatusUtils.isBeingPrepared(hoaDon.getTrangThai());
            boolean reassignment = OrderStatusUtils.isDelivering(hoaDon.getTrangThai())
                    && !Boolean.TRUE.equals(hoaDon.getDaNhanGiaoHang());
            if (!firstAssignment && !reassignment) {
                forwardHoaDonListWithError(request, response, "Chỉ phân công hoặc đổi shipper khi đơn đang chuẩn bị hoặc shipper chưa nhận hàng.");
                return;
            }

            String deliveryMaNV = trimToNull(request.getParameter("deliveryMaNV"));
            if (deliveryMaNV == null) {
                forwardHoaDonListWithError(request, response, "Vui lòng chọn nhân viên giao hàng.");
                return;
            }

            boolean eligibleCourier = false;
            for (NhanVien employee : nhanVienDAO.findDeliveryEmployees()) {
                if (employee != null && deliveryMaNV.equalsIgnoreCase(trimToNull(employee.getMaNV()))) {
                    eligibleCourier = true;
                    break;
                }
            }
            if (!eligibleCourier) {
                forwardHoaDonListWithError(request, response, "Nhân viên giao hàng đã chọn không còn hoạt động hoặc không đúng vai trò.");
                return;
            }

            String employeeCode = assignedMaNV != null ? assignedMaNV : currentMaNV;
            if (!commitWorkflowState(hoaDon, employeeCode, deliveryMaNV, false, "DANG_GIAO", false)) {
                forwardHoaDonListWithError(request, response, "Đơn vừa được cập nhật bởi người khác. Vui lòng tải lại danh sách.");
                return;
            }
            response.sendRedirect(request.getContextPath() + "/hoadon");
            return;
        }

        if (!OrderStatusUtils.isBeingPrepared(hoaDon.getTrangThai())) {
            forwardHoaDonListWithError(request, response, "Đơn chưa sẵn sàng để hoàn tất.");
            return;
        }

        String employeeCode = assignedMaNV != null ? assignedMaNV : currentMaNV;
        if (!commitWorkflowState(hoaDon, employeeCode, trimToNull(hoaDon.getMaNVGiaoHang()),
                Boolean.TRUE.equals(hoaDon.getDaNhanGiaoHang()), "HOAN_THANH", true)) {
            forwardHoaDonListWithError(request, response, "Đơn vừa được cập nhật bởi người khác. Vui lòng tải lại danh sách.");
            return;
        }
        response.sendRedirect(request.getContextPath() + "/hoadon");
    }

    private void handleDeliveryWorkflow(HoaDon hoaDon, String currentMaNV, String action,
                                        HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String assignedDeliveryMaNV = trimToNull(hoaDon.getMaNVGiaoHang());
        if (assignedDeliveryMaNV == null || !assignedDeliveryMaNV.equalsIgnoreCase(currentMaNV)) {
            forwardHoaDonListWithError(request, response, "Hóa đơn này không được giao cho bạn.");
            return;
        }

        String normalizedAction = trimToNull(action);
        if ("claim".equalsIgnoreCase(normalizedAction)) {
            if (!OrderStatusUtils.isDelivering(hoaDon.getTrangThai())) {
                forwardHoaDonListWithError(request, response, "Đơn chưa sẵn sàng để giao.");
                return;
            }
            if (Boolean.TRUE.equals(hoaDon.getDaNhanGiaoHang())) {
                forwardHoaDonListWithError(request, response, "Bạn đã xác nhận nhận đơn này rồi.");
                return;
            }

            if (!commitWorkflowState(hoaDon, trimToNull(hoaDon.getMaNV()), currentMaNV,
                    true, hoaDon.getTrangThai(), false)) {
                forwardHoaDonListWithError(request, response, "Đơn vừa được cập nhật bởi người khác. Vui lòng tải lại danh sách.");
                return;
            }
            response.sendRedirect(request.getContextPath() + "/hoadon");
            return;
        }

        if (!"complete".equalsIgnoreCase(normalizedAction)) {
            forwardHoaDonListWithError(request, response, "Hành động không hợp lệ.");
            return;
        }

        if (!Boolean.TRUE.equals(hoaDon.getDaNhanGiaoHang())) {
            forwardHoaDonListWithError(request, response, "Bạn cần xác nhận nhận đơn trước.");
            return;
        }

        if (!OrderStatusUtils.isDelivering(hoaDon.getTrangThai())) {
            forwardHoaDonListWithError(request, response, "Đơn chưa ở trạng thái đang giao.");
            return;
        }

        if (!commitWorkflowState(hoaDon, trimToNull(hoaDon.getMaNV()), currentMaNV,
                true, "HOAN_THANH", true)) {
            forwardHoaDonListWithError(request, response, "Đơn vừa được cập nhật bởi người khác. Vui lòng tải lại danh sách.");
            return;
        }
        response.sendRedirect(request.getContextPath() + "/hoadon");
    }

    private boolean commitWorkflowState(HoaDon expectedInvoice, String maNV, String maNVGiaoHang,
                                        boolean daNhanGiaoHang, String trangThai, boolean markRevenue) {
        EntityManager em = utils.JPAUtil.EMF.createEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            String maDatHang = trimToNull(expectedInvoice.getMaDatHang());
            DatHang order = maDatHang != null
                    ? em.find(DatHang.class, maDatHang, LockModeType.PESSIMISTIC_WRITE)
                    : null;
            HoaDon invoice = em.find(HoaDon.class, expectedInvoice.getMaHD(), LockModeType.PESSIMISTIC_WRITE);
            if (invoice == null || !matchesExpectedWorkflowState(invoice, expectedInvoice)) {
                tx.rollback();
                return false;
            }

            invoice.setMaNV(trimToNull(maNV));
            invoice.setMaNVGiaoHang(trimToNull(maNVGiaoHang));
            invoice.setDaNhanGiaoHang(daNhanGiaoHang);
            invoice.setTrangThai(trangThai);

            if (order != null) {
                order.setMaNV(trimToNull(maNV));
                order.setMaNVGiaoHang(trimToNull(maNVGiaoHang));
                order.setDaNhanGiaoHang(daNhanGiaoHang);
                order.setTrangThai(trangThai);
            }

            if (markRevenue) {
                doanhThuDAO.upsertForHoaDon(em, invoice);
            }

            tx.commit();
            return true;
        } catch (RuntimeException ex) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw ex;
        } finally {
            em.close();
        }
    }

    private boolean matchesExpectedWorkflowState(HoaDon current, HoaDon expected) {
        return sameCode(current.getMaDatHang(), expected.getMaDatHang())
                && sameCode(current.getMaNV(), expected.getMaNV())
                && sameCode(current.getMaNVGiaoHang(), expected.getMaNVGiaoHang())
                && Objects.equals(current.getDaNhanGiaoHang(), expected.getDaNhanGiaoHang())
                && Objects.equals(OrderStatusUtils.normalize(current.getTrangThai()),
                OrderStatusUtils.normalize(expected.getTrangThai()));
    }

    private boolean sameCode(String first, String second) {
        String normalizedFirst = trimToNull(first);
        String normalizedSecond = trimToNull(second);
        return normalizedFirst == null
                ? normalizedSecond == null
                : normalizedFirst.equalsIgnoreCase(normalizedSecond);
    }

    // =========================
    // HÀM HỖ TRỢ
    // =========================
    private BigDecimal parseBigDecimalOrZero(String value) {
        if (value == null || value.trim().isEmpty()) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(value.trim());
    }

    private BigDecimal computeThanhTien(BigDecimal tongTien, BigDecimal giamGia, String providedThanhTien) {
        BigDecimal normalizedTongTien = tongTien != null ? tongTien : BigDecimal.ZERO;
        BigDecimal normalizedGiamGia = giamGia != null ? giamGia : BigDecimal.ZERO;
        BigDecimal computed = normalizedTongTien.subtract(normalizedGiamGia);
        if (computed.signum() < 0) {
            throw new IllegalArgumentException("Giảm giá không được lớn hơn tổng tiền.");
        }

        BigDecimal provided = parseNullableBigDecimal(providedThanhTien);
        if (provided != null && provided.compareTo(computed) != 0) {
            return computed;
        }

        return computed;
    }

    private BigDecimal parseNullableBigDecimal(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return new BigDecimal(value.trim());
    }

    private void prepareCreateFormDefaults(HttpServletRequest request, TaiKhoan currentUser, HttpSession session) {
        String defaultMaDatHang = trimToNull(request.getParameter("maDatHang"));
        request.setAttribute("defaultMaDatHang", defaultMaDatHang);
        request.setAttribute("nextMaHD", dao.generateNextMaHD());
        request.setAttribute("defaultMaNV", resolveInvoiceEmployeeCode(currentUser, session, defaultMaDatHang, request.getParameter("maNV")));
    }

    private boolean isLocked(HoaDon hoaDon) {
        return hoaDon != null && dao.isLocked(hoaDon.getMaHD());
    }

    private boolean canManageHoaDon(TaiKhoan currentUser, HttpSession session) {
        return currentUser != null
                && (RoleUtils.isManagerRole(currentUser.getVaiTro())
                || RoleUtils.isEmployeeRole(currentUser.getVaiTro()));
    }

    private boolean canManageHoaDon(HoaDon hoaDon, TaiKhoan currentUser, HttpSession session) {
        if (hoaDon == null || currentUser == null) {
            return false;
        }

        if (RoleUtils.isManagerRole(currentUser.getVaiTro())) {
            return true;
        }

        if (!RoleUtils.isEmployeeRole(currentUser.getVaiTro())) {
            return false;
        }

        String currentMaNV = resolveCurrentMaNV(currentUser, session);
        return currentMaNV != null && currentMaNV.equalsIgnoreCase(resolveHoaDonEmployeeCode(hoaDon));
    }

    private List<HoaDon> resolveVisibleHoaDonList(TaiKhoan currentUser, String currentMaNV) {
        if (currentUser == null) {
            return Collections.emptyList();
        }

        if (RoleUtils.isManagerRole(currentUser.getVaiTro())) {
            return dao.findAll();
        }

        if (RoleUtils.isDeliveryRole(currentUser.getVaiTro())) {
            return dao.findVisibleForDelivery(currentMaNV);
        }

        if (RoleUtils.isEmployeeRole(currentUser.getVaiTro())) {
            return dao.findVisibleForEmployee(currentMaNV);
        }

        return Collections.emptyList();
    }

    private List<HoaDon> resolveVisibleHoaDonList(TaiKhoan currentUser, HttpSession session, Map<String, String> orderEmployeeMap, Map<String, String> orderDeliveryMap) {
        if (currentUser == null) {
            return Collections.emptyList();
        }

        if (RoleUtils.isManagerRole(currentUser.getVaiTro())) {
            return dao.findAll();
        }

        if (RoleUtils.isEmployeeRole(currentUser.getVaiTro())) {
            String currentMaNV = resolveCurrentMaNV(currentUser, session);
            if (currentMaNV == null) {
                return Collections.emptyList();
            }

            List<HoaDon> visibleHoaDon = new ArrayList<>();
            for (HoaDon hoaDon : dao.findAll()) {
                if (hoaDon == null) {
                    continue;
                }

                String hoaDonEmployeeCode = resolveHoaDonEmployeeCode(hoaDon, orderEmployeeMap);
                if (currentMaNV.equalsIgnoreCase(hoaDonEmployeeCode)) {
                    visibleHoaDon.add(hoaDon);
                }
            }
            return visibleHoaDon;
        }

        if (RoleUtils.isDeliveryRole(currentUser.getVaiTro())) {
            String currentMaNV = resolveCurrentMaNV(currentUser, session);
            if (currentMaNV == null) {
                return Collections.emptyList();
            }

            List<HoaDon> visibleHoaDon = new ArrayList<>();
            for (HoaDon hoaDon : dao.findAll()) {
                if (hoaDon == null) {
                    continue;
                }

                String hoaDonMaNV = trimToNull(hoaDon.getMaNV());
                String deliveryMaNV = null;
                String maDatHang = trimToNull(hoaDon.getMaDatHang());
                if (maDatHang != null && orderDeliveryMap != null) {
                    deliveryMaNV = trimToNull(orderDeliveryMap.get(maDatHang));
                }

                if (currentMaNV.equalsIgnoreCase(hoaDonMaNV)
                        || currentMaNV.equalsIgnoreCase(deliveryMaNV)) {
                    visibleHoaDon.add(hoaDon);
                }
            }
            return visibleHoaDon;
        }

        return Collections.emptyList();
    }

    private TaiKhoan resolveCurrentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object user = session != null ? session.getAttribute("user") : null;
        return user instanceof TaiKhoan ? (TaiKhoan) user : null;
    }

    private String resolveCurrentMaNV(TaiKhoan currentUser, HttpSession session) {
        if (currentUser == null) {
            return null;
        }

        String maNV = trimToNull(currentUser.getMaNV());
        if (maNV != null && nhanVienDAO.findActiveById(maNV) != null) {
            return maNV;
        }

        if (session != null) {
            String loginPhone = trimToNull((String) session.getAttribute("loginPhone"));
            if (loginPhone != null) {
                NhanVien nhanVien = nhanVienDAO.findByPhone(loginPhone);
                if (nhanVien != null && trimToNull(nhanVien.getMaNV()) != null) {
                    return trimToNull(nhanVien.getMaNV());
                }
            }
        }

        String tenDangNhap = trimToNull(currentUser.getTenDangNhap());
        if (tenDangNhap == null) {
            return null;
        }

        return taiKhoanDAO.findMaNVByUsername(tenDangNhap);
    }

    private String resolveInvoiceEmployeeCode(TaiKhoan currentUser, HttpSession session, String maDatHang, String requestedMaNV) {
        String orderMaNV = resolveOrderEmployeeCode(maDatHang);
        if (orderMaNV != null) {
            return orderMaNV;
        }

        String currentMaNV = resolveCurrentMaNV(currentUser, session);
        if (currentMaNV != null) {
            return currentMaNV;
        }

        String trimmedRequestedMaNV = trimToNull(requestedMaNV);
        if (trimmedRequestedMaNV != null) {
            return trimmedRequestedMaNV;
        }

        return null;
    }

    private String resolveOrderEmployeeCode(String maDatHang) {
        String normalizedMaDatHang = trimToNull(maDatHang);
        if (normalizedMaDatHang == null) {
            return null;
        }

        DatHang order = datHangDAO.findById(normalizedMaDatHang);
        if (order == null) {
            return null;
        }

        return trimToNull(order.getMaNV());
    }

    private Map<String, String> buildOrderEmployeeMap() {
        Map<String, String> orderEmployeeMap = new HashMap<>();
        for (DatHang order : datHangDAO.findAll()) {
            if (order == null) {
                continue;
            }

            String maDatHang = trimToNull(order.getMaDatHang());
            String maNV = trimToNull(order.getMaNV());
            if (maDatHang != null && maNV != null) {
                orderEmployeeMap.put(maDatHang, maNV);
            }
        }
        return orderEmployeeMap;
    }

    private Map<String, String> buildOrderDeliveryMap() {
        Map<String, String> orderDeliveryMap = new HashMap<>();
        for (DatHang order : datHangDAO.findAll()) {
            if (order == null) {
                continue;
            }

            String maDatHang = trimToNull(order.getMaDatHang());
            String maNVGiaoHang = trimToNull(order.getMaNVGiaoHang());
            if (maDatHang != null && maNVGiaoHang != null) {
                orderDeliveryMap.put(maDatHang, maNVGiaoHang);
            }
        }
        return orderDeliveryMap;
    }

    private Map<String, String> buildHoaDonMaNVMap(List<HoaDon> hoaDons, Map<String, String> orderEmployeeMap) {
        Map<String, String> hoaDonMaNVMap = new HashMap<>();
        if (hoaDons == null || hoaDons.isEmpty()) {
            return hoaDonMaNVMap;
        }

        for (HoaDon hoaDon : hoaDons) {
            if (hoaDon == null) {
                continue;
            }

            String maHD = trimToNull(hoaDon.getMaHD());
            String maNV = resolveHoaDonEmployeeCode(hoaDon, orderEmployeeMap);
            if (maHD != null && maNV != null) {
                hoaDonMaNVMap.put(maHD, maNV);
            }
        }

        return hoaDonMaNVMap;
    }

    private String resolveHoaDonEmployeeCode(HoaDon hoaDon) {
        return resolveHoaDonEmployeeCode(hoaDon, buildOrderEmployeeMap());
    }

    private String resolveHoaDonEmployeeCode(HoaDon hoaDon, Map<String, String> orderEmployeeMap) {
        if (hoaDon == null) {
            return null;
        }

        String hoaDonMaNV = trimToNull(hoaDon.getMaNV());
        if (hoaDonMaNV != null) {
            return hoaDonMaNV;
        }

        String maDatHang = trimToNull(hoaDon.getMaDatHang());
        if (maDatHang == null || orderEmployeeMap == null) {
            return null;
        }

        return trimToNull(orderEmployeeMap.get(maDatHang));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private boolean hasText(String value) {
        return trimToNull(value) != null;
    }

    private void forwardHoaDonListWithError(HttpServletRequest request, HttpServletResponse response, String message)
            throws ServletException, IOException {
        request.setAttribute("error", message);
        listHoaDon(request, response);
    }

    private java.util.Map<String, Boolean> buildLockedMap(List<String> ids) {
        java.util.Map<String, Boolean> lockedMap = new java.util.HashMap<>();
        if (ids != null) {
            for (String id : ids) {
                if (id != null) {
                    lockedMap.put(id, Boolean.TRUE);
                }
            }
        }
        return lockedMap;
    }
}
