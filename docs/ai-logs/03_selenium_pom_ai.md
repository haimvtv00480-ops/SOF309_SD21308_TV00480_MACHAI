# Nhật ký AI: Thiết kế Selenium Page Object Model & Kịch bản UI (Tuần 3 - Y4 P1)

## 1. Ngữ cảnh & Mục tiêu
* **Giai đoạn:** Tuần 3 (Y4 - Phần 1) - Xây dựng khung Selenium WebDriver 4 theo mô hình Page Object Model (POM) cho các màn hình thực tế của `QuanLyCafe`.
* **Mục tiêu kỹ thuật:**
  * Tách biệt hoàn toàn Locator vào `src/test/java/com/poly/sof309/ui/pages/` và kịch bản test vào `src/test/java/com/poly/sof309/ui/tests/`.
  * Dùng `WebDriverWait` + `ExpectedConditions` trong `BasePage`, tuyệt đối không dùng `Thread.sleep()`.
  * Quản lý trình duyệt bằng `DriverManager` (`ThreadLocal<WebDriver>`), hỗ trợ cờ `--headless=new` trên môi trường CI và chụp ảnh màn hình lỗi vào `screenshots/`.

## 2. Câu lệnh đã gửi cho AI (Prompt)
> "Hãy đọc các tệp JSP thực tế trong `QuanLyCafe` (`login.jsp`, `register.jsp`, `forgot-password.jsp`, `sanpham/list.jsp`, `sanpham/form.jsp`, `khuyenmai/form.jsp`, `nhanvien/form.jsp`) và xây dựng kiến trúc Selenium Page Object Model gồm `DriverManager`, `BasePage`, `LoginPage`, `RegisterPage`, `ForgotPasswordPage`, `ProductPage`, `PromotionPage`, `EmployeePage` cùng các lớp kiểm thử `LoginTest` và `CrudTest`. Không dùng `Thread.sleep()`, ưu tiên `By.id()` và `By.cssSelector()` khớp đúng thuộc tính DOM thật."

## 3. Kết quả do AI sinh ra (Raw Output - Tóm tắt)
* AI sinh khung `DriverManager`, `BasePage`, 6 lớp Page Object và 2 lớp test UI (`LoginTest`, `CrudTest`), kèm tiện ích chụp ảnh lỗi `ScreenshotOnFailureExtension`.

## 4. Chỉnh sửa của Sinh viên & Lý do sửa
* **Những lỗi locator trong file mẫu ban đầu đã phát hiện và sửa theo JSP thật:**
  1. File `LoginPage.java` mẫu của template dùng `By.id("username")` và `By.id("error-message")`, nhưng `login.jsp` thật của `QuanLyCafe` dùng `By.id("loginId")`, `By.cssSelector("button.btn-login")` và `By.cssSelector(".error-message")`. Đã sửa lại toàn bộ locator khớp 100% DOM thật.
  2. Trong `khuyenmai/form.jsp`, chuyển đổi giữa giảm phần trăm và giảm số tiền dùng radio `input[name='loaiGiamGiaChoice'][value='PERCENT'|'AMOUNT']` để kích hoạt script bật/tắt `#percentPanel` và `#amountPanel`. Đã bổ sung thao tác chọn radio trước khi nhập liệu trong `PromotionPage`.
  3. Dùng `@EnabledIfSystemProperty(named = "ui.tests.enabled", matches = "true")` thay cho `@Disabled` cứng để khi chạy `mvn test` không có server Tomcat local sẽ bỏ qua UI test an toàn, còn khi chạy demo local chỉ cần truyền `-Dui.tests.enabled=true -Dapp.baseUrl=http://localhost:8080/QuanLyCafe`.
  4. Dùng `java.nio.file.Files.copy` trong `DriverManager.captureScreenshot()` thay vì `commons-io` để giảm phụ thuộc thư viện ngoài không cần thiết.
