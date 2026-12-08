# Nhật ký AI: Thiết kế Đặc tả, Test Plan & Bộ Test Case bằng AI RAG (Tuần 1 - Y2)

## 1. Ngữ cảnh & Mục tiêu
* **Giai đoạn:** Tuần 1 (Y1 & Y2) - Phân tích mã nguồn dự án Web `QuanLyCafe` (`QuanLyCafe cuoi (2).zip`) để xây dựng tài liệu đặc tả nghiệp vụ (`docs/SPECIFICATIONS.md`), kế hoạch kiểm thử (`docs/TEST_PLAN.md`) và bộ kịch bản kiểm thử chi tiết (`docs/TEST_CASES.md`).
* **Mục tiêu:** Áp dụng kỹ thuật Phân vùng tương đương (EP), Phân tích giá trị biên (BVA), Bảng quyết định (Decision Table) và Chuyển đổi trạng thái (State Transition) dựa trực tiếp trên mã nguồn Servlet, Service, Filter và JSP thực tế của hệ thống.

## 2. Câu lệnh đã gửi cho AI (Prompt)
> "Bạn là QA Lead. Dưới đây là mã nguồn và đặc tả hệ thống Web Quản Lý Quán Cafe (Jakarta EE / JSP-Servlet / Hibernate) gồm các module: Auth (`LoginServlet`, `RegisterServlet`, `ForgotPasswordServlet`, `PasswordResetService`), Phân quyền (`AuthFilter`, `RoleUtils`), Sản phẩm (`SanPhamServlet`, `FileUtil`), Khuyến mãi (`KhuyenMaiServlet`), Nhân viên (`NhanVienServlet`, `NhanVienService`), Tài khoản (`TaiKhoanServlet`), Khách hàng (`KhachHangServlet`), Hóa đơn (`HoaDonServlet`, `OrderStatusUtils`) và Cửa hàng khách hàng (`CustomerShopServlet`). Hãy áp dụng kỹ thuật Phân vùng tương đương, Phân tích giá trị biên, Bảng quyết định và Chuyển đổi trạng thái để xây dựng `SPECIFICATIONS.md`, `TEST_PLAN.md` và bộ `TEST_CASES.md` chi tiết cho cả Unit Test (JUnit 5) và UI Automation (Selenium POM)."

## 3. Kết quả do AI sinh ra (Raw Output - Tóm tắt)
* AI đã sinh bộ khung tài liệu gồm:
  * Đặc tả các chức năng Login, Register, Forgot Password, CRUD Sản phẩm, Khuyến mãi, Nhân viên, Hóa đơn.
  * Kế hoạch kiểm thử chia 6 tuần theo lộ trình môn SOF309.
  * Danh sách ca kiểm thử ban đầu với các giá trị biên phổ thông (ví dụ giả định tên đăng nhập `username` dài 5-20 ký tự, mật khẩu tối thiểu 8 ký tự có ký tự đặc biệt, đơn giá `> 0`).

## 4. Chỉnh sửa của Sinh viên & Lý do sửa
* **Những điểm AI giả định lệch so với mã nguồn `QuanLyCafe` thực tế cần chỉnh lại:**
  1. **Tên trường và độ dài mật khẩu:** Mẫu mặc định AI giả định mật khẩu tối thiểu 8 ký tự và trường đăng nhập là `username`, nhưng mã nguồn thật trong `login.jsp`, `register.jsp`, `RegisterServlet.java` và `PasswordResetService.java` sử dụng `loginId` (SĐT 8-15 số hoặc username) và yêu cầu mật khẩu tối thiểu **6 ký tự** (`matKhau.length() < 6`).
  2. **Giá trị biên Đơn giá sản phẩm:** AI đề xuất `donGia <= 0` là lỗi, nhưng kiểm tra `SanPhamServlet.java` dòng 262 cho thấy điều kiện thực tế là `donGia.compareTo(BigDecimal.ZERO) < 0` (chỉ chặn giá âm, biên `0` được chấp nhận).
  3. **Ràng buộc nghiệp vụ đặc thù bị thiếu ở bản nháp đầu:** Đã bổ sung trực tiếp từ code thật các ca kiểm thử quan trọng:
     * Hết phiên khách hàng sau 600 giây (`AuthFilter.CUSTOMER_IDLE_TIMEOUT_SECONDS = 600`) và chống Open Redirect `returnUrl` trong `LoginServlet`.
     * OTP 6 chữ số có hạn 5 phút và khóa sau 5 lần nhập sai (`PasswordResetService`).
     * Ngưỡng tồn kho sắp hết `LOW_STOCK_THRESHOLD = 10` (`SanPhamDAO`), chặn xóa sản phẩm có lịch sử sử dụng, tự động ghi `LichSuGiaSanPham` khi đổi giá, phân quyền riêng `ADMIN` cho nút `toggle-sale`.
     * Khuyến mãi `PERCENT` yêu cầu nghiêm ngặt `0 < phanTramGiam < 100` (biên `0` và `100` đều lỗi) và `AMOUNT` yêu cầu `> 0`.
     * Nhân viên đủ 18 tuổi (`!ngaySinh.isAfter(LocalDate.now().minusYears(18))`) và cơ chế xóa mềm giữ đơn đã hoàn thành (`NhanVienService`).
     * Máy trạng thái `OrderStatusUtils.canTransition` khóa đơn `HOAN_THANH`/`DA_HUY`.
* **Tài liệu hoàn thiện sau khi đối chiếu mã nguồn:** Đã cập nhật đầy đủ vào `docs/SPECIFICATIONS.md`, `docs/TEST_PLAN.md` và 66 ca kiểm thử chuẩn trong `docs/TEST_CASES.md`.
