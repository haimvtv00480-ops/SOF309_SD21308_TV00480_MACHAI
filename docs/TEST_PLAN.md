# KẾ HOẠCH KIỂM THỬ (TEST PLAN)

* **Dự án:** Hệ thống Web Quản Lý Quán Cafe (`QuanLyCafe`)
* **Môn học:** SOF309 - Kiểm thử nâng cao cùng AI
* **Sinh viên / Lớp:** Mạc Hải - TV00480 - Lớp SD21308
* **Repository:** `SOF309_SD21308_TV00480_MACHAI`
* **Phiên bản tài liệu:** 1.0

---

## 1. MỤC TIÊU KIỂM THỬ

1. Xác minh tính đúng đắn của toàn bộ nghiệp vụ cốt lõi trong ứng dụng Web `QuanLyCafe` dựa trên tài liệu đặc tả [SPECIFICATIONS.md](./SPECIFICATIONS.md).
2. Kiểm thử đơn vị (Unit Testing) cho tầng Controller/Service/Utility bằng **JUnit 5** (áp dụng `@ParameterizedTest`, `@CsvSource`, `assertThrows()`, `@Timeout`) nhằm phát hiện sớm lỗi biên, lỗi định dạng và lỗi ngoại lệ nghiệp vụ.
3. Xây dựng khung kiểm thử giao diện tự động (UI Automation Testing) theo kiến trúc **Selenium WebDriver 4 + Page Object Model (POM)** kết hợp **TestNG** (`groups`, `dependsOnMethods`, `@DataProvider`, `ITestListener` tự động chụp ảnh lỗi vào `screenshots/`).
4. Tự động hóa quy trình kiểm thử liên tục (CI/CD) bằng **GitHub Actions** với chế độ Chrome Headless và xuất báo cáo `target/surefire-reports/` cùng `screenshots/` lên Artifacts.
5. Lưu vết đầy đủ minh chứng ứng dụng AI (RAG, sinh Unit Test, sinh POM, phân tích Debug, cấu hình CI/CD và Code Review) tại thư mục `docs/ai-logs/`.

---

## 2. PHẠM VI KIỂM THỬ

### 2.1. Trong phạm vi (In-Scope)
* **Module Xác thực (Authentication):**
  * Đăng nhập (`/login`) bằng SĐT / tên đăng nhập, đối chiếu mật khẩu băm PBKDF2, chống đăng nhập tài khoản nhân viên đã xóa mềm, bảo vệ `returnUrl` chống Open Redirect, hết phiên khách hàng sau 600 giây.
  * Đăng ký khách hàng (`/register`): kiểm tra bắt buộc, độ dài mật khẩu >= 6, khớp xác nhận mật khẩu, chống trùng SĐT.
  * Quên mật khẩu & OTP (`/forgot-password`): định dạng email, mã OTP 6 chữ số, thời hạn 5 phút, giới hạn 5 lần nhập sai, đặt lại mật khẩu mới.
* **Module Phân quyền (Authorization / RBAC):**
  * Kiểm tra `AuthFilter` và `RoleUtils` cho 4 nhóm vai trò (`Admin/Quản lý`, `Nhân viên`, `Giao hàng`, `Khách hàng`) và khách vãng lai.
* **Module Quản lý Sản phẩm (`/sanpham`):**
  * Xem danh sách, tìm kiếm từ khóa, lọc hàng sắp hết (`<= 10`), thêm mới, cập nhật (ghi nhận `LichSuGiaSanPham` khi đổi giá), xóa (chặn xóa khi đã có lịch sử bán/giá), upload ảnh hợp lệ/không hợp lệ, Admin bật/tắt trạng thái bán (`toggle-sale`).
* **Module Quản lý Khuyến mãi (`/khuyenmai`):**
  * Tạo/sửa/xóa voucher `VCxxxx`, giảm theo phần trăm (`0 < x < 100`) kèm mức giảm tối đa, giảm theo số tiền (`> 0`), ràng buộc `ngayKetThuc >= ngayBatDau`.
* **Module Quản lý Nhân viên (`/nhanvien`):**
  * Thêm/sửa nhân viên với ràng buộc tuổi `>= 18`, kiểm tra định dạng ngày/lương, xóa mềm giữ lại đơn hàng/doanh thu đã hoàn thành.
* **Module Tài khoản, Khách hàng & Hóa đơn (`/taikhoan`, `/khachhang`, `/hoadon`):**
  * Ràng buộc 1 nhân viên - 1 tài khoản, chống trùng username/maKH, chặn xóa khách hàng còn giao dịch, máy trạng thái hóa đơn (`OrderStatusUtils.canTransition`), khóa sửa/xóa hóa đơn đã thanh toán.
* **Giao diện Khách hàng (`/customer-shop`):**
  * Hiển thị sản phẩm đang bán, khuyến mãi còn hiệu lực, giỏ hàng và luồng thanh toán.

### 2.2. Ngoài phạm vi (Out-of-Scope)
* Kiểm thử chịu tải / hiệu năng cao (Load Testing, Stress Testing với JMeter/k6).
* Kiểm thử thâm nhập bảo mật chuyên sâu (Penetration Testing) và hạ tầng mạng/firewall.
* Kiểm thử tích hợp thật tới cổng thanh toán SePay Production và máy chủ SMTP Gmail thật (thay thế bằng mô phỏng/mock hoặc cấu hình kiểm thử riêng).

---

## 3. CHIẾN LƯỢC & KỸ THUẬT KIỂM THỬ

### 3.1. Các cấp độ kiểm thử

| Cấp độ | Công cụ / Framework | Đối tượng áp dụng | Tiêu chuẩn áp dụng |
| :--- | :--- | :--- | :--- |
| **Unit Test (Y3)** | JUnit 5 (`junit-jupiter`) | Logic validation, Servlet/Controller, Service, `RoleUtils`, `OrderStatusUtils`, `PasswordUtils`, `OtpUtils` | `@ParameterizedTest` + `@CsvSource`, `assertThrows()`, `@Timeout(2s)`, chạy độc lập không cần DB thật |
| **UI Automation (Y4 - P1)** | Selenium WebDriver 4 + POM | `LoginPage`, `RegisterPage`, `ForgotPasswordPage`, `ProductPage`, `PromotionPage`, `EmployeePage` | Tách biệt hoàn toàn Locator khỏi Test Class; dùng `WebDriverWait` + `ExpectedConditions`, không dùng `Thread.sleep()` |
| **Test Framework (Y4 - P2)** | TestNG (`testng.xml`) | Suite Smoke & Regression UI | `@Test(groups = "smoke" / "regression")`, `dependsOnMethods`, `@DataProvider`, `ITestListener` chụp ảnh lỗi vào `screenshots/` |
| **CI/CD Automation (Y5)** | GitHub Actions (`test.yml`) | Tự động chạy khi `push` / `pull_request` | Ubuntu runner, JDK 17, Chrome `--headless=new`, upload `target/surefire-reports/` và `screenshots/` |

### 3.2. Kỹ thuật thiết kế Test Case
1. **Phân vùng tương đương (Equivalence Partitioning - EP):** Chia miền đầu vào hợp lệ và không hợp lệ cho mật khẩu, email, SĐT, đơn giá, tồn kho, phần trăm giảm giá, kiểu giảm giá, đuôi tệp ảnh, vai trò người dùng.
2. **Phân tích giá trị biên (Boundary Value Analysis - BVA):**
   * Độ dài mật khẩu: `5` (không hợp lệ), `6` (biên dưới hợp lệ), `7` (hợp lệ).
   * Đơn giá sản phẩm: `-1` (lỗi), `0` (biên hợp lệ), `1` / `35000` (hợp lệ).
   * Tồn kho sản phẩm: `-1` (lỗi), `0` (sắp hết), `10` (biên sắp hết `LOW_STOCK_THRESHOLD`), `11` (bình thường).
   * Phần trăm khuyến mãi: `-1`, `0` (lỗi), `0.01` (biên dưới hợp lệ), `50` (hợp lệ), `99.99` (biên trên hợp lệ), `100` (lỗi).
   * Số tiền khuyến mãi: `-1000`, `0` (lỗi), `1` (biên hợp lệ).
   * Tuổi nhân viên: `18 tuổi - 1 ngày` (lỗi), `đúng 18 tuổi` (biên hợp lệ), `18 tuổi + 1 ngày` (hợp lệ).
   * Số lần nhập sai OTP: lần `4` (cho thử lại), lần `5` (hủy phiên OTP).
3. **Bảng quyết định (Decision Table):** Kiểm thử ma trận phân quyền `AuthFilter` (5 nhóm vai trò x các nhóm endpoint).
4. **Chuyển đổi trạng thái (State Transition):** Kiểm thử luồng trạng thái hóa đơn `CHO_NHAN -> DANG_LAM -> DANG_GIAO -> HOAN_THANH / DA_HUY`.

---

## 4. MÔI TRƯỜNG & CÔNG CỤ KIỂM THỬ

* **Hệ điều hành:** Windows 11 (Local) và Ubuntu Latest (GitHub Actions CI).
* **JDK & Build Tool:** JDK 17+ (`maven.compiler.source/target = 17`), Apache Maven 3.9+.
* **Trình duyệt:** Google Chrome (Local UI có giao diện; CI chạy cờ `--headless=new --no-sandbox --disable-dev-shm-usage`).
* **Server & CSDL (cho kiểm thử tích hợp/UI thật):** Apache Tomcat 10.1 (Jakarta EE 10), Microsoft SQL Server (dữ liệu test tách biệt, không dùng dữ liệu thật).
* **An toàn cấu hình:** Mọi tệp cấu hình chứa thông tin đăng nhập (`email.properties`, `sepay.properties`, `persistence.xml`) không được đưa lên GitHub; sử dụng tệp mẫu `.example` với giá trị giả lập.

---

## 5. LỘ TRÌNH THỰC HIỆN (TUẦN 1 - TUẦN 7)

| Giai đoạn | Thời gian | Nội dung chính | Sản phẩm bàn giao |
| :--- | :---: | :--- | :--- |
| **Tuần 1 (Y1, Y2)** | 02/11 - 08/11 | Tích hợp mã nguồn `QuanLyCafe`, hoàn thiện `SPECIFICATIONS.md`, thiết kế `TEST_PLAN.md` và `TEST_CASES.md` bằng AI RAG | Repo chuẩn tên, `SPECIFICATIONS.md`, `TEST_PLAN.md`, `TEST_CASES.md`, `01_test_design_ai.md` |
| **Tuần 2 (Y3)** | 09/11 - 15/11 | Viết JUnit 5 Unit Test cho Controller/Logic (`@ParameterizedTest`, `@CsvSource`, `assertThrows`, `@Timeout`) | `AuthControllerTest`, `ProductControllerTest`, `PromotionAndOrderControllerTest`, `02_junit_script_ai.md` |
| **Tuần 3 (Y4 - P1)** | 16/11 - 22/11 | Xây dựng Selenium Page Object Model và kịch bản UI cơ bản với `WebDriverWait` | `DriverManager`, 6 Page Classes (`ui/pages/*`), `LoginTest`, `CrudTest` |
| **Tuần 4 (Y4 - P2)** | 23/11 - 29/11 | Nâng cấp TestNG Framework: `groups`, `dependsOnMethods`, `@DataProvider`, `ITestListener` chụp ảnh lỗi, `testng.xml` | `testng.xml`, `TestListener.java`, `screenshots/`, `03_selenium_pom_ai.md` |
| **Tuần 5 (Y5, Y6)** | 30/11 - 06/12 | Cấu hình GitHub Actions `.github/workflows/test.yml` chạy Headless & upload Artifacts, phân tích log debug bằng AI | Tab Actions Pass (Xanh), Artifacts báo cáo + ảnh lỗi, `04_debug_logs_ai.md`, `05_github_actions_ai.md` |
| **Tuần 6 (Y6)** | 07/12 - 10/12 | AI Code Review tối ưu mã test, rà soát đủ 6 file `docs/ai-logs/`, chuẩn bị Slide thuyết trình và đóng gói `.zip` | `06_code_review_ai.md`, Slide bảo vệ (`docs/SLIDE_OUTLINE_BAO_VE.md`), gói nộp bài |
| **Tuần 7** | 11/12 - 16/12 | Bảo vệ Assignment: thuyết trình (3-5 phút), demo trực tiếp local + Actions (3 phút), vấn đáp | Điểm nghiệm thu đạt chuẩn A (8.0 - 10.0) |

---

## 6. TIÊU CHÍ BẮT ĐẦU (ENTRY) & HOÀN THÀNH (EXIT)

### 6.1. Tiêu chí bắt đầu (Entry Criteria)
* Mã nguồn `QuanLyCafe` biên dịch sạch với Maven/JDK 17.
* Tài liệu đặc tả [SPECIFICATIONS.md](./SPECIFICATIONS.md) khớp với code Servlet và JSP thực tế.
* Dữ liệu kiểm thử (tài khoản Admin, Nhân viên, Giao hàng, Khách hàng mẫu) đã sẵn sàng ở môi trường test cục bộ.

### 6.2. Tiêu chí hoàn thành (Exit Criteria)
* 100% ca kiểm thử Unit Test (JUnit 5) thực thi **Pass** (`0 Failures`, `0 Errors`).
* 100% ca kiểm thử UI nhóm `smoke` chạy ổn định trên Chrome Local và Headless CI.
* Cơ chế chụp ảnh lỗi `ITestListener` sinh tệp `.png` trong `screenshots/` khi có ca fail mô phỏng.
* Pipeline GitHub Actions hoàn tất màu xanh và đính kèm đủ `target/surefire-reports/` + `screenshots/`.
* Đầy đủ 6 tệp nhật ký minh chứng trong `docs/ai-logs/`.

---

## 7. QUẢN LÝ RỦI RO & BIỆN PHÁP GIẢM THIỂU

| Rủi ro | Mức độ | Biện pháp giảm thiểu |
| :--- | :---: | :--- |
| Lệch Locator HTML giữa POM và JSP thực tế (`loginId` vs `username`, `tenSP` vs `name`) | Cao | Đọc trực tiếp từng tệp JSP trong `QuanLyCafe`, ưu tiên `By.id()` và `By.name()`, tránh XPath tuyệt đối |
| Test UI bị flaky do độ trễ render hoặc chuyển trang bất đồng bộ | Trung bình | Bắt buộc dùng `WebDriverWait` + `ExpectedConditions`, loại bỏ hoàn toàn `Thread.sleep()` |
| Unit Test phụ thuộc SQL Server / SMTP thật gây fail trên GitHub Actions | Cao | Tách logic kiểm tra/xử lý biên để Unit Test chạy hoàn toàn độc lập bộ nhớ (in-memory), không gọi DB/SMTP thật |
| Lộ thông tin nhạy cảm (`email.properties`, `sepay.properties`, `persistence.xml`) khi push GitHub | Cao | Đưa vào `.gitignore`, chỉ commit tệp mẫu `.example` dùng dữ liệu giả định |
| Dữ liệu rác phát sinh sau khi chạy Selenium CRUD test | Trung bình | Dùng tiền tố định danh `AUTO_TEST_` và thiết lập chuỗi `dependsOnMethods` để tạo rồi dọn sạch bản ghi |
