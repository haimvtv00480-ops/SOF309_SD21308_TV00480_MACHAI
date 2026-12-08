# Nhật ký AI: Viết Unit Test Controller với JUnit 5 nâng cao (Tuần 2 - Y3)

## 1. Ngữ cảnh & Mục tiêu
* **Giai đoạn:** Tuần 2 (Y3) - Chuyển hóa các ca kiểm thử từ `docs/TEST_CASES.md` thành bộ Unit Test JUnit 5 tự động chạy qua `mvn test`.
* **Mục tiêu kỹ thuật:**
  * Kiểm thử trực tiếp các lớp tiện ích thật từ `QuanLyCafe` (`utils.RoleUtils`, `utils.OrderStatusUtils`, `utils.PasswordUtils`, `utils.OtpUtils`).
  * Áp dụng `@ParameterizedTest` + `@CsvSource` cho kiểm thử giá trị biên và ma trận phân quyền.
  * Áp dụng `assertThrows()` cho ngoại lệ nghiệp vụ (trùng SĐT, OTP hết hạn/sai quá 5 lần, giá/tồn kho âm, ảnh sai định dạng, xóa sản phẩm có lịch sử, khuyến mãi ngoài `(0, 100)`, nhân viên chưa đủ 18 tuổi).
  * Áp dụng `@Timeout(value = 2, unit = TimeUnit.SECONDS)` cho thuật toán băm PBKDF2, sinh OTP và máy trạng thái đơn hàng.

## 2. Câu lệnh đã gửi cho AI (Prompt)
> "Dựa trên `docs/SPECIFICATIONS.md`, `docs/TEST_CASES.md` và mã nguồn `QuanLyCafe`, hãy tách logic kiểm tra hợp lệ độc lập cơ sở dữ liệu và viết 3 lớp JUnit 5 Unit Test trong `src/test/java/com/poly/sof309/controllers/`: `AuthControllerTest`, `ProductControllerTest`, `PromotionAndOrderControllerTest`. Bắt buộc sử dụng `@ParameterizedTest` + `@CsvSource`, `assertThrows()`, `@Timeout` và `@Tag(\"smoke\"/\"regression\")`, đảm bảo chạy độc lập không cần SQL Server thật."

## 3. Kết quả do AI sinh ra (Raw Output - Tóm tắt)
* AI sinh lớp `AuthValidator`, `CafeBusinessValidator` cùng 3 lớp test JUnit 5 kiểm thử các hàm đăng ký, phân quyền, sản phẩm, khuyến mãi, nhân viên và chuyển trạng thái hóa đơn.

## 4. Chỉnh sửa của Sinh viên & Lý do sửa
* **Các điểm đã rà soát và hiệu chỉnh:**
  1. Tích hợp trực tiếp 4 lớp gốc từ `QuanLyCafe` (`RoleUtils`, `OrderStatusUtils`, `PasswordUtils`, `OtpUtils`) vào `src/main/java/utils/` thay vì viết hàm giả lập để kiểm thử đúng mã nguồn thật của dự án.
  2. Hiệu chỉnh thông điệp ngoại lệ kỳ vọng trong `assertEquals` khớp chính xác từng ký tự tiếng Việt có dấu với `RegisterServlet`, `PasswordResetService`, `SanPhamServlet`, `FileUtil`, `KhuyenMaiServlet` và `NhanVienServlet`.
  3. Bổ sung ca kiểm thử bảo mật chống Open Redirect (`//evil.example`, `https://evil.example`) và chặn upload file không phải ảnh (`.jsp`, `.exe`, `.svg`).
  4. Xác nhận biên `donGia = 0` và `soLuongTon = 0` hợp lệ (không âm), đồng thời kiểm thử đúng biên `LOW_STOCK_THRESHOLD = 10` (`10 -> true`, `11 -> false`) và biên tuổi nhân viên dùng `LocalDate` cố định để tránh test bị lệch theo ngày chạy.
