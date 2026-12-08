# Nhật ký AI: Phân tích Log Lỗi & Gỡ lỗi Kiểm thử cùng AI (Tuần 5 - Y6)

## 1. Ngữ cảnh & Mục tiêu
* **Giai đoạn:** Tuần 5 (Y5 & Y6) - Ghi nhận các lỗi thực tế phát sinh trong quá trình xây dựng và thực thi kiểm thử JUnit 5, Selenium POM và TestNG trên `QuanLyCafe`, cách đưa stack trace/log cho AI phân tích nguyên nhân gốc rễ và cách khắc phục triệt để.

## 2. Câu lệnh đã gửi cho AI (Prompt)
> "Khi tích hợp cả JUnit 5 (Tuần 2) và TestNG (Tuần 4) trong cùng `pom.xml` với `maven-surefire-plugin:3.2.5`, tôi gặp 2 lỗi thực tế:
> 1) Khi chạy offline (`mvn -o test`), Maven báo lỗi `Cannot access central ... org.apache.maven.surefire:surefire-logger-api:jar:3.2.5 has not been downloaded`.
> 2) Khi thêm `org.testng:testng` vào `pom.xml`, Surefire mặc định ưu tiên provider TestNG khiến các class JUnit 5 (`@ParameterizedTest`, `@Test`) bị bỏ qua không chạy.
> 3) Khi chạy thử Selenium với `LoginPage` mẫu cũ, Selenium báo `NoSuchElementException: Unable to locate element: #username`.
> Hãy phân tích nguyên nhân gốc và đề xuất giải pháp khắc phục chuẩn, không làm yếu bài test."

## 3. Kết quả do AI sinh ra (Raw Output - Tóm tắt)
* AI phân tích từng nguyên nhân:
  1. `surefire-logger-api:3.2.5` là dependency của plugin Surefire chưa được tải về `.m2/repository`, cần chạy Maven ở chế độ online một lần hoặc chỉ định rõ provider version đồng bộ.
  2. Theo cơ chế auto-detect của Maven Surefire, khi cả `testng` và `junit-jupiter` cùng có mặt trên classpath, Surefire có thể chọn nhầm provider. Giải pháp là khai báo tường minh `surefire-junit-platform` cho build mặc định và tách profile `testng` dùng `surefire-testng` kèm `testng.xml`.
  3. Lỗi `NoSuchElementException` do `login.jsp` của `QuanLyCafe` dùng `id="loginId"` thay vì `id="username"`, cần cập nhật `LoginPage` và bọc chờ bằng `WebDriverWait`.

## 4. Chỉnh sửa của Sinh viên & Lý do sửa
* **Các bước xử lý đã áp dụng và xác minh trong dự án:**
  1. Trong `pom.xml`, gắn tường minh `surefire-junit-platform:3.2.5` cho `default-test` (kèm `<exclude>**/*TestNG*.java</exclude>`) và tách profile `<id>testng</id>` dùng `surefire-testng:3.2.5` với `<suiteXmlFile>testng.xml</suiteXmlFile>`.
  2. Cập nhật toàn bộ locator trong `LoginPage`, `RegisterPage`, `ForgotPasswordPage`, `ProductPage`, `PromotionPage`, `EmployeePage` khớp chính xác thuộc tính `id`/`name`/`css` trong `src/main/webapp/views/**/*.jsp`.
  3. Bổ sung `DriverManager.captureScreenshot()` trong cả `ScreenshotOnFailureExtension` (JUnit 5) và `TestListener` (TestNG) để mọi lỗi giao diện đều tự động lưu ảnh chụp màn hình vào `screenshots/`.
  4. Xác minh lại toàn bộ các lệnh `mvn clean test`, `mvn test -Dtest=*ControllerTest`, `mvn test -Dgroups=smoke` và `mvn test -Ptestng` đều trả về `BUILD SUCCESS` (exit code 0).
