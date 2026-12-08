# ĐẶC TẢ NGHIỆP VỤ HỆ THỐNG QUẢN LÝ QUÁN CAFE (SPECIFICATIONS)

> Tài liệu đặc tả nghiệp vụ chi tiết trích xuất từ mã nguồn dự án `QuanLyCafe` (`QuanLyCafe cuoi (2).zip`), dùng làm ngữ cảnh (Context) cho quy trình thiết kế Test Plan, Test Cases, JUnit 5 Unit Test và Selenium Page Object Model trong môn **SOF309 - Kiểm thử nâng cao cùng AI**.

---

## 1. THÔNG TIN CHUNG DỰ ÁN

* **Tên đề tài:** Hệ thống Web Quản Lý Quán Cafe (`QuanLyCafe` / `CafeManagement`)
* **Sinh viên / Repository:** `SOF309_SD21308_TV00480_MACHAI`
* **Công nghệ nền tảng:**
  * Ngôn ngữ & Build: Java 17, Maven (`packaging: war`, `finalName: QuanLyCafe`)
  * Web Layer: Jakarta Servlet 6.0, JSP 3.1, JSTL 3.0
  * Persistence Layer: Jakarta Persistence (JPA 3.1), Hibernate ORM 6.4.4.Final
  * Cơ sở dữ liệu: Microsoft SQL Server (`mssql-jdbc:12.6.1.jre11`)
  * Tiện ích tích hợp: Jakarta Mail 2.0.1 (gửi OTP khôi phục mật khẩu), SePay IPN/Webhook (thanh toán chuyển khoản), PBKDF2WithHmacSHA256 (băm mật khẩu 210.000 vòng lặp, salt 16 byte)
* **URL chạy local:** `http://localhost:8080/QuanLyCafe` (hoặc `http://localhost:8080` khi triển khai tại root context)

---

## 2. KIẾN TRÚC & THỰC THỂ DỮ LIỆU

### 2.1. Danh sách 13 Entity chính (`src/main/java/entity/`)
1. `TaiKhoan`: `maNV`, `maKH`, `tenDangNhap`, `matKhau` (PBKDF2), `vaiTro`, `trangThai`
2. `NhanVien`: `maNV`, `hoTen`, `ngaySinh`, `ngayVaoLam`, `gioiTinh`, `sdt`, `email`, `diaChi`, `chucVu`, `luong`, `daXoa` (xóa mềm)
3. `KhachHang`: `maKH`, `hoTen`, `sdt`, `email`, `diaChi`
4. `SanPham`: `maSP`, `tenSP`, `loaiSP`, `sizeSP`, `donGia`, `soLuongTon`, `moTa`, `thanhPhan`, `hinhAnh`
5. `LichSuGiaSanPham`: `maSP`, `giaCu`, `giaMoi`, `ngayApDung`, `lyDo`
6. `Size`: kích cỡ đồ uống (`S`, `M`, `L`)
7. `KhuyenMai`: `maKM`, `tenKM`, `loaiGiamGia` (`PERCENT` / `AMOUNT`), `phanTramGiam`, `soTienGiam`, `mucGiamToiDa`, `ngayBatDau`, `ngayKetThuc`, `moTa`
8. `GioHang` & `ChiTietGioHang`: giỏ hàng và chi tiết món đặt
9. `DatHang`: đơn đặt hàng của khách hàng (`maDatHang`, `maNV`, `trangThai`, ...)
10. `HoaDon` & `ChiTietHoaDon`: hóa đơn thanh toán (`maHD`, `maKH`, `maNV`, `maNVGiaoHang`, `daNhanGiaoHang`, `maDatHang`, `maKM`, `ngayLap`, `tongTien`, `giamGia`, `thanhTien`, `soDienThoai`, `diaChiGiaoHang`, `trangThai`)
11. `DoanhThu`: bản ghi doanh thu gắn với `maHD` đã hoàn thành

### 2.2. Vai trò người dùng & Ma trận phân quyền (`RoleUtils` & `AuthFilter`)

| Nhóm vai trò | Giá trị chuẩn hóa (`RoleUtils.normalize`) | Trang chủ mặc định | Phạm vi truy cập hợp lệ |
| :--- | :--- | :--- | :--- |
| **Quản lý / Admin** | `ADMIN`, `QUANLY`, `MANAGER` | `/dashboard` | Toàn bộ màn hình quản trị (`/dashboard`, `/sanpham`, `/khuyenmai`, `/nhanvien`, `/taikhoan`, `/khachhang`, `/hoadon`, `/dathang`, `/giohang`, `/lichsugiasanpham`, `/giaohang-home`). Riêng `ADMIN` được bật/tắt trạng thái bán (`toggle-sale`) trên `/sanpham`. |
| **Nhân viên** | `NHANVIEN`, `EMPLOYEE`, `STAFF` | `/nhanvien-home` | `/nhanvien-home`, `/nhanvien-donhang`, `/hoadon`, `/sanpham` (chỉ xem danh sách), `/khuyenmai` (chỉ xem danh sách), `/lichsugiasanpham`. Không được truy cập `/dashboard`, `/nhanvien`, `/taikhoan`, `/khachhang`, form thêm/sửa sản phẩm hoặc khuyến mãi. |
| **Giao hàng (Shipper)** | `GIAOHANG`, `DELIVERY`, `SHIPPER` | `/giaohang-home` | `/giaohang-home`, `/giaohang-donhang`, `/hoadon` (xử lý nhận giao / hoàn tất đơn giao hàng). Không được truy cập `/dashboard`, `/sanpham`, `/nhanvien`, `/taikhoan`, `/khachhang`. |
| **Khách hàng** | `KHACHHANG`, `CUSTOMER` | `/customer-shop` | `/customer-shop`, `/customer-portal`, `/views/customer/*`. Tự động hết phiên sau **600 giây (10 phút)** không hoạt động (`CUSTOMER_IDLE_TIMEOUT_SECONDS = 600`) và chuyển về `/login?returnUrl=%2Fcustomer-shop&sessionExpired=1`. |
| **Khách vãng lai (Chưa đăng nhập)** | `null` | `/login` | Các đường dẫn công khai: `/`, `/index.jsp`, `/home`, `/login`, `/register`, `/forgot-password`, `/logout`, `/customer-shop`, `/payment-session`, `/sepay-ipn`, `/sepay-webhook`, tài nguyên tĩnh (`/css/*`, `/js/*`, `/images/*`, `/uploads/*`). |

---

## 3. DANH SÁCH URL & QUY TẮC NGHIỆP VỤ CHI TIẾT (BUSINESS RULES)

### 3.1. Xác thực người dùng (Authentication)

#### A. Đăng nhập (`/login` - `LoginServlet` & `LoginDAO`)
* **Giao diện:** `/views/auth/login.jsp`
* **Trường form (HTML Locator):**
  * `loginId` (`id="loginId"`, `name="loginId"`, bắt buộc) - chấp nhận số điện thoại (8–15 chữ số) hoặc `tenDangNhap`; Servlet cũng chấp nhận tham số dự phòng `sdt` hoặc `username`.
  * `password` (`id="password"`, `name="password"`, bắt buộc)
  * Nút submit: `button.btn-login[type="submit"]`
  * Thông báo lỗi: `.error-message`; thông báo thành công: `.success-message`; thông báo hết phiên: `.session-expired-message`
* **Quy tắc xử lý:**
  1. Kiểm tra đăng nhập theo SĐT (`\d{8,15}`) qua `NhanVienDAO` -> `KhachHangDAO` -> `TaiKhoanDAO`, hoặc theo `tenDangNhap` qua `TaiKhoanDAO`. Nếu CSDL chưa sẵn sàng, fallback sang `AuthStore`.
  2. Đối chiếu mật khẩu qua `PasswordUtils.matches(plain, stored)` (hỗ trợ cả mật khẩu băm `PBKDF2$...` và mật khẩu cũ, tự động nâng cấp băm khi đăng nhập thành công).
  3. Từ chối đăng nhập nếu tài khoản nhân viên đã bị xóa mềm (`daXoa = true` / `findActiveById == null`).
  4. Thành công: lưu `session["user"]`, `session["role"]`. Với khách hàng, đặt `maxInactiveInterval = 600` và kiểm tra `returnUrl` an toàn (chỉ cho phép đường dẫn nội bộ bắt đầu bằng `/` và không bắt đầu bằng `//` nhằm chống Open Redirect).
  5. Thất bại: hiển thị `"Sai số điện thoại hoặc mật khẩu!"`. Lỗi kết nối DB: hiển thị `"Không thể đăng nhập lúc này. Kiểm tra kết nối cơ sở dữ liệu."`.

#### B. Đăng ký khách hàng (`/register` - `RegisterServlet`)
* **Giao diện:** `/views/auth/register.jsp`
* **Trường form (HTML Locator):**
  * `hoTen` (`id="hoTen"`, bắt buộc)
  * `sdt` (`id="sdt"`, bắt buộc)
  * `matKhau` (`id="matKhau"`, bắt buộc, `minlength="6"`)
  * `xacNhanMatKhau` (`id="xacNhanMatKhau"`, bắt buộc, `minlength="6"`)
  * `email` (`id="email"`, tùy chọn)
  * `diaChi` (`id="diaChi"`, tùy chọn)
  * Nút submit: `button.btn-register[type="submit"]`
* **Quy tắc validation:**
  1. Để trống `hoTen`, `sdt`, `matKhau` hoặc `xacNhanMatKhau` -> `"Họ tên, số điện thoại và mật khẩu không được để trống!"`.
  2. `matKhau` khác `xacNhanMatKhau` -> `"Xác nhận mật khẩu không khớp!"`.
  3. Độ dài `matKhau < 6` -> `"Mật khẩu phải có ít nhất 6 ký tự!"`.
  4. SĐT đã có tài khoản (`taiKhoanDAO.existsById(maKH)`) -> `"Số điện thoại này đã có tài khoản. Hãy đăng nhập."`.
  5. Thành công: tự sinh `maKH` (nếu chưa có trong bảng `KhachHang`), băm mật khẩu bằng `PasswordUtils.hash()`, gán vai trò `"KHACHHANG"`, tạo phiên đăng nhập (timeout 600s) và chuyển hướng `/customer-shop`.

#### C. Quên mật khẩu & OTP (`/forgot-password` - `ForgotPasswordServlet` & `PasswordResetService`)
* **Giao diện:** `/views/auth/forgot-password.jsp`
* **Trường form:** `email` (`id="email"`), `otp` (`id="otp"`, `maxlength="6"`), `newPassword` (`id="newPassword"`), `confirmPassword` (`id="confirmPassword"`).
* **Quy tắc nghiệp vụ:**
  1. Bước gửi OTP (`action=send`):
     * Email sai định dạng (`^[^@\s]+@[^@\s]+\.[^@\s]+$`) -> `"Vui lòng nhập email hợp lệ."`.
     * Email không gắn với tài khoản nào -> `"Không tìm thấy tài khoản gắn với email này trong hệ thống."`.
     * Sinh mã OTP 6 chữ số ngẫu nhiên bằng `SecureRandom` (`OtpUtils.generateSixDigitCode()`), hiệu lực **5 phút** (`OTP_TTL_MS = 300000`), tối đa **5 lần nhập sai** (`MAX_OTP_ATTEMPTS = 5`).
  2. Bước đặt lại mật khẩu (`action=reset`):
     * Chưa yêu cầu OTP -> `"Vui lòng yêu cầu mã xác thực trước."`.
     * Email không khớp phiên -> `"Email không khớp với yêu cầu đã gửi mã."`.
     * OTP quá 5 phút -> xóa phiên OTP, báo `"Mã xác thực đã hết hạn. Vui lòng gửi lại mã mới."`.
     * Nhập sai >= 5 lần -> xóa phiên OTP, báo `"Bạn đã nhập sai quá nhiều lần. Vui lòng gửi lại mã mới."`.
     * OTP sai -> tăng bộ đếm lỗi, báo `"Mã xác thực không đúng."`.
     * Mật khẩu mới < 6 ký tự -> `"Mật khẩu mới phải có ít nhất 6 ký tự."`.
     * Xác nhận mật khẩu không khớp -> `"Xác nhận mật khẩu không khớp."`.
     * Thành công -> cập nhật mật khẩu băm PBKDF2, xóa phiên hiện tại, chuyển hướng `/login` với thông báo `"Đổi mật khẩu thành công. Vui lòng đăng nhập lại."`.

---

### 3.2. Quản lý Sản phẩm (`/sanpham` - `SanPhamServlet` & `FileUtil`)
* **Giao diện:** `/views/sanpham/list.jsp` và `/views/sanpham/form.jsp`
* **Trường form (`form.jsp`):** `maSP` (readonly, tự sinh), `tenSP` (bắt buộc), `loaiSP`, `sizeSP` (`S, M, L`), `donGia` (`number`, `min="0"`, `step="0.01"`), `soLuongTon` (`number`, `min="0"`), `hinhAnhFile` (`file`, chấp nhận `png/jpg/jpeg/webp/gif`), `thanhPhan`, `moTa`.
* **Quy tắc nghiệp vụ & biên:**
  1. **Phân quyền:** Chỉ Quản lý (`ADMIN`/`QUANLY`/`MANAGER`) được thêm/sửa/xóa; Nhân viên chỉ xem danh sách (thao tác trái phép báo `"Bạn chỉ có quyền xem danh sách sản phẩm."`). Chỉ `ADMIN` được đổi trạng thái Đang bán/Ngừng bán (`toggle-sale`), sai quyền báo `"Chỉ tài khoản Admin mới được thay đổi trạng thái bán sản phẩm."`.
  2. **Tìm kiếm & Lọc tồn kho:** Tìm theo `keyword` (mã, tên, loại, mô tả, thành phần) và lọc hàng sắp hết (`lowStock=1`) với ngưỡng `LOW_STOCK_THRESHOLD = 10` (`soLuongTon <= 10`).
  3. **Validation Thêm/Sửa:**
     * `tenSP` trống -> `"Tên sản phẩm không được để trống!"`.
     * `donGia < 0` -> `"Đơn giá không được nhỏ hơn 0!"`. (Đơn giá = 0 là giá trị biên hợp lệ theo logic hiện tại).
     * `soLuongTon < 0` -> `"Số lượng tồn không được nhỏ hơn 0!"`.
     * `soLuongTon` không phải số nguyên (ví dụ chuỗi chữ/số thập phân) -> `"Số lượng tồn phải là số nguyên!"`.
     * Upload ảnh: kích thước tối đa 5 MB (`maxFileSize = 5 * 1024 * 1024`), chỉ cho phép đuôi `.png`, `.jpg`, `.jpeg`, `.webp`, `.gif`; sai đuôi ném `ServletException("Ảnh sản phẩm chỉ hỗ trợ PNG, JPG, JPEG, WEBP hoặc GIF.")`.
  4. **Lịch sử giá tự động:** Khi cập nhật sản phẩm mà `donGia` mới khác `giaCu`, hệ thống tự động tạo bản ghi `LichSuGiaSanPham` (lý do `"Cập nhật giá sản phẩm"`) trong cùng giao dịch (`dao.updateWithHistory`).
  5. **Ràng buộc xóa:** Nếu sản phẩm đã phát sinh bán hàng, chi tiết đơn hoặc lịch sử giá (`dao.hasUsageHistory(maSP) == true`), chặn xóa và báo `"Không thể xóa sản phẩm đã có lịch sử bán, chi tiết đơn hàng hoặc lịch sử giá."`.

---

### 3.3. Quản lý Khuyến mãi (`/khuyenmai` - `KhuyenMaiServlet`)
* **Giao diện:** `/views/khuyenmai/list.jsp` và `/views/khuyenmai/form.jsp`
* **Trường form (`form.jsp`):** `tenKM` (bắt buộc), radio `loaiGiamGiaChoice` (`PERCENT` / `AMOUNT`, đồng bộ vào hidden `#loaiGiamGiaHidden`), `phanTramGiam`, `mucGiamToiDa`, `soTienGiam`, `ngayBatDau`, `ngayKetThuc`, `moTa`.
* **Quy tắc nghiệp vụ & biên:**
  1. Tự sinh mã voucher 6 ký tự dạng `VC` + 4 ký tự `[A-Z0-9]` duy nhất.
  2. `tenKM` trống -> `"Tên khuyến mãi không được để trống!"`.
  3. Kiểu giảm giá không thuộc `PERCENT`/`AMOUNT` -> `IllegalArgumentException("Vui lòng chọn kiểu giảm giá.")`.
  4. Kiểu `PERCENT`: `phanTramGiam` bắt buộc thỏa mãn `0 < phanTramGiam < 100` (biên `0` và `100` đều KHÔNG hợp lệ -> `"Phần trăm giảm phải lớn hơn 0 và nhỏ hơn 100."`).
  5. Kiểu `AMOUNT`: `soTienGiam` bắt buộc `> 0` (biên `0` hoặc âm -> `"Số tiền giảm phải lớn hơn 0."`).
  6. Ngày áp dụng: nếu cả `ngayBatDau` và `ngayKetThuc` đều có giá trị và `ngayKetThuc < ngayBatDau` -> `"Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu!"`.
  7. Nhập ký tự không phải số cho giá trị giảm -> `"Giá trị giảm không hợp lệ!"`.

---

### 3.4. Quản lý Nhân viên (`/nhanvien` - `NhanVienServlet` & `NhanVienService`)
* **Giao diện:** `/views/nhanvien/list.jsp` và `/views/nhanvien/form.jsp`
* **Trường form (`form.jsp`):** `maNV` (readonly, tự sinh), `hoTen` (bắt buộc), `ngaySinh` (bắt buộc, `max=${ngaySinhMax}`), `ngayVaoLam`, `gioiTinh` (`Nam`/`Nữ`), `sdt`, `email`, `diaChi`, `chucVu`, `luong`.
* **Quy tắc nghiệp vụ & biên:**
  1. `hoTen` trống -> `"Họ tên không được để trống!"`.
  2. `ngaySinh` trống -> `"Ngày sinh không được để trống!"`.
  3. Tuổi tối thiểu **18 tuổi**: `!ngaySinh.isAfter(LocalDate.now().minusYears(18))`. Nếu chưa đủ 18 tuổi -> `"Nhân viên phải đủ 18 tuổi trở lên!"`.
  4. Sai định dạng ngày -> `"Ngày sinh hoặc ngày vào làm không hợp lệ!"`. Sai định dạng số lương -> `"Lương phải là số!"`.
  5. **Xóa mềm nhân viên (`NhanVienService.deleteEmployee`):**
     * Giữ lại toàn bộ đơn đặt hàng/hóa đơn đã hoàn thành hoặc đã ghi nhận `DoanhThu`.
     * Xóa các đơn/hóa đơn đang xử lý (chưa hoàn thành) gắn với nhân viên.
     * Đánh dấu `employee.setDaXoa(Boolean.TRUE)` thay vì xóa vật lý bản ghi.

---

### 3.5. Quản lý Tài khoản, Khách hàng & Quy trình Hóa đơn

* **Tài khoản (`/taikhoan` - `TaiKhoanServlet`):**
  * Bắt buộc chọn `maNV` đang tồn tại, nhập `tenDangNhap` (không trùng) và `matKhau`.
  * Mỗi nhân viên chỉ được có tối đa 1 tài khoản (`"Nhân viên này đã có tài khoản!"`).
  * Chế độ `kind=delivery` chỉ cho phép chọn nhân viên có chức vụ giao hàng (`"Chế độ này chỉ cho phép chọn nhân viên giao hàng."`).
  * Vai trò tự động ánh xạ từ `NhanVien.chucVu` (`Manager -> Admin`, `Delivery -> GiaoHang`, còn lại -> `NhanVien`).
* **Khách hàng (`/khachhang` - `KhachHangServlet`):**
  * Bắt buộc `maKH` (không trùng khi tạo mới) và `hoTen`.
  * Chặn xóa nếu khách hàng đã có lịch sử đơn hàng/hóa đơn (`"Không thể xóa khách hàng vì còn lịch sử đơn hàng hoặc hóa đơn."`).
* **Hóa đơn & Trạng thái đơn hàng (`/hoadon` - `HoaDonServlet`, `OrderStatusUtils`):**
  * Tạo mới hóa đơn: bắt buộc `maKH` tồn tại, `maNV` không trống; nếu có `maDatHang` hoặc `maKM` thì phải tồn tại trong CSDL. Trạng thái khởi tạo là `CHO_NHAN`.
  * Máy trạng thái (`OrderStatusUtils.canTransition`):
    * `CHO_NHAN` -> `DANG_LAM` / `DANG_GIAO` / `HOAN_THANH` / `DA_HUY`
    * `DANG_LAM` -> `DANG_GIAO` / `HOAN_THANH` / `DA_HUY`
    * `DANG_GIAO` -> `HOAN_THANH` / `DA_HUY`
    * `HOAN_THANH` hoặc `DA_HUY` -> trạng thái kết thúc, KHÔNG cho chuyển trạng thái tiếp (`false`), và hóa đơn đã thanh toán bị khóa không cho sửa/xóa (`"Hóa đơn đã thanh toán nên không thể chỉnh sửa."` / `"Hóa đơn đã thanh toán nên không thể xóa."`).
  * Điều phối shipper: chỉ Quản lý được đổi shipper (`action=reassign-delivery`) sau khi đơn đang giao và đã nhận hàng.
