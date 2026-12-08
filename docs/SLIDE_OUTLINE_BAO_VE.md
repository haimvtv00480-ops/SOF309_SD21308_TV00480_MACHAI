# DÀN Ý SLIDE THUYẾT TRÌNH & CHUẨN BỊ BẢO VỆ (TUẦN 6 & TUẦN 7)

> Tài liệu chuẩn bị cho Tuần 6 (hoàn thiện hồ sơ điểm A - Y6) và Tuần 7 (bảo vệ Assignment chính thức 3–5 phút thuyết trình + 3 phút demo + vấn đáp).

---

## PHẦN I. CẤU TRÚC 10 SLIDE THUYẾT TRÌNH

### Slide 1: Trang bìa - Thông tin dự án
* **Môn học:** SOF309 - Kiểm thử nâng cao cùng AI
* **Đề tài:** Kiểm thử tự động hệ thống Web Quản Lý Quán Cafe (`QuanLyCafe`)
* **Sinh viên:** Mạc Hải - MSSV: TV00480 - Lớp: SD21308
* **Giảng viên hướng dẫn:** ThS. Trần Quang Bình
* **Repository:** `SOF309_SD21308_TV00480_MACHAI`

### Slide 2: Tổng quan hệ thống Web `QuanLyCafe` (Y1)
* Công nghệ: Java 17, Jakarta Servlet 6.0, JSP/JSTL 3.0, Hibernate 6.4, SQL Server, PBKDF2, Jakarta Mail OTP, SePay IPN.
* 4 nhóm vai trò: `Admin/Quản lý`, `Nhân viên`, `Giao hàng`, `Khách hàng`.
* Các phân hệ chính: Xác thực (Đăng nhập, Đăng ký, Quên mật khẩu OTP), Quản lý Sản phẩm & Lịch sử giá, Khuyến mãi, Nhân viên (xóa mềm), Hóa đơn & Điều phối giao hàng, Cửa hàng khách hàng.

### Slide 3: Kiến trúc kiểm thử toàn diện
* Sơ đồ 4 tầng:
  1. **Y2 (Design):** `SPECIFICATIONS.md` -> AI RAG -> `TEST_PLAN.md` + 66 `TEST_CASES.md`.
  2. **Y3 (Unit Test):** JUnit 5 (`@ParameterizedTest`, `@CsvSource`, `assertThrows`, `@Timeout`).
  3. **Y4 (UI Automation):** Selenium WebDriver 4 + Page Object Model (6 Page Classes) + TestNG (`groups`, `dependsOnMethods`, `@DataProvider`, `ITestListener` + `screenshots/`).
  4. **Y5 & Y6 (CI/CD & AI Logs):** GitHub Actions (Chrome Headless + Artifacts) + 6 tệp minh chứng `docs/ai-logs/`.

### Slide 4: Kế hoạch kiểm thử & Ma trận Test Case (Y2)
* Kỹ thuật áp dụng: Phân vùng tương đương (EP), Phân tích giá trị biên (BVA), Bảng quyết định (RBAC), Chuyển đổi trạng thái (Order Workflow).
* Phân bổ 66 Test Case: Auth & OTP (25), RBAC (7), Sản phẩm (14), Khuyến mãi (7), Nhân viên/Tài khoản/Khách hàng (8), Hóa đơn & Shop (5).
* Nêu 3 điểm biên thực tế nổi bật: mật khẩu 5 vs 6 ký tự, khuyến mãi `0% / 0.01% / 99.99% / 100%`, tuổi nhân viên `18 tuổi - 1 ngày` vs `đúng 18 tuổi`.

### Slide 5: Kết quả Unit Test JUnit 5 (Y3)
* 3 lớp test: `AuthControllerTest`, `ProductControllerTest`, `PromotionAndOrderControllerTest`.
* Kiểm thử trực tiếp mã nguồn thật `RoleUtils`, `OrderStatusUtils`, `PasswordUtils`, `OtpUtils` cùng `AuthValidator`, `CafeBusinessValidator`.
* Chụp màn hình kết quả lệnh `mvn test` đạt `BUILD SUCCESS` (100% Pass, 0 Failures, 0 Errors).

### Slide 6: Kiến trúc Selenium Page Object Model (Y4 - P1)
* Cấu trúc tách biệt: `ui/utils/DriverManager.java`, `ui/pages/BasePage.java` + 6 Page Objects (`LoginPage`, `RegisterPage`, `ForgotPasswordPage`, `ProductPage`, `PromotionPage`, `EmployeePage`).
* Giải pháp chống flaky: 100% dùng `WebDriverWait` + `ExpectedConditions`, loại bỏ `Thread.sleep()`.
* Khớp locator theo DOM JSP thật (`id="loginId"`, `name="loaiGiamGiaChoice"`, `button.btn-save`).

### Slide 7: Nâng cấp TestNG Framework (Y4 - P2)
* Cấu hình `testng.xml` phân nhóm `smoke` và `regression`.
* `dependsOnMethods`: chuỗi tạo -> sửa -> xóa sản phẩm đảm bảo không để lại dữ liệu rác.
* `@DataProvider`: kiểm thử đăng nhập lặp nhiều bộ tài khoản.
* `ITestListener`: tự động chụp ảnh màn hình lỗi lưu vào `screenshots/`.

### Slide 8: Tự động hóa CI/CD với GitHub Actions (Y5)
* Workflow `.github/workflows/test.yml` kích hoạt khi `push` / `pull_request` lên `main`.
* Chạy JDK 17 + Chrome `--headless=new` trên Ubuntu.
* Tự động upload `target/surefire-reports/` và `screenshots/` lên Artifacts.
* Ảnh chụp màn hình tab Actions xanh (Success) và file zip Artifacts đã tải về.

### Slide 9: Minh chứng sử dụng AI & Hiệu chỉnh của sinh viên (Y6)
* Đủ 6 tệp trong `docs/ai-logs/` (`01` đến `06`).
* Bảng so sánh những điểm AI giả định sai so với code thật và cách sinh viên sửa:
  * `username` -> `loginId`, mật khẩu tối thiểu `8` -> `6` ký tự.
  * `donGia <= 0` -> thực tế `SanPhamServlet` chỉ chặn `< 0`.
  * Bổ sung kiểm thử bảo mật Open Redirect (`returnUrl`), đuôi ảnh `.jsp/.exe`, giới hạn 5 lần sai OTP và xóa mềm nhân viên.

### Slide 10: Kết luận & Kịch bản Demo trực tiếp
* Tổng kết tiêu chí đạt chuẩn Rubric Y1–Y6.
* Trình tự demo 3 phút: (1) Chạy `mvn test` Unit Test -> (2) Chạy Selenium UI local với `QuanLyCafe` -> (3) Mở tab GitHub Actions & Artifacts -> (4) Mở thư mục `docs/ai-logs/`.

---

## PHẦN II. GỢI Ý TRẢ LỜI 3 CÂU HỎI VẤN ĐÁP TRỌNG TÂM (TUẦN 7)

1. **Cách phân tích giá trị biên trong Test Case của bạn?**
   * Trích xuất điều kiện so sánh trực tiếp từ mã nguồn Servlet/Service (`<`, `<=`, `>`, `>=`), sau đó chọn bộ 3 điểm (dưới biên, tại biên, trên biên). Ví dụ: `RegisterServlet` kiểm tra `matKhau.length() < 6` nên kiểm thử biên `5` (lỗi), `6` (hợp lệ); `KhuyenMaiServlet` kiểm tra `phanTramGiam <= 0 || phanTramGiam >= 100` nên kiểm thử `0`, `0.01`, `99.99`, `100`; `NhanVienServlet` kiểm tra `!ngaySinh.isAfter(today.minusYears(18))` nên kiểm thử `today - 18 năm` và `today - 18 năm + 1 ngày`.
2. **Giải thích cấu trúc Page Object Model và cách tổ chức Locator?**
   * Tách mỗi màn hình JSP thành một class kế thừa `BasePage` (chứa `WebDriverWait`), toàn bộ `By` locator khai báo `private final` trong Page Class và chỉ lộ ra các hành động nghiệp vụ (`login()`, `fillAndSubmitProduct()`, `createPercentPromotion()`). Test Class chỉ gọi hành động và viết `assert`, không chứa `By.*`. Nhờ đó khi giao diện đổi CSS/ID chỉ cần sửa tại 1 nơi.
3. **Chỉ ra điểm nào AI làm sai mà bạn đã tự tay chỉnh sửa lại?**
   * Nêu cụ thể 3 điểm có bằng chứng trong `docs/ai-logs/01_test_design_ai.md` và `03_selenium_pom_ai.md`: (a) AI dùng locator mẫu `By.id("username")` trong khi `login.jsp` dùng `By.id("loginId")`; (b) AI giả định mật khẩu 8 ký tự và giá > 0 trong khi code thật là 6 ký tự và giá >= 0; (c) AI bỏ sót radio `loaiGiamGiaChoice` ẩn/hiện panel trên `khuyenmai/form.jsp`.
