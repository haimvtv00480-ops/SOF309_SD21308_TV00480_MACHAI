# Nhật ký AI: Code Review & Tối ưu Mã nguồn Kiểm thử (Tuần 6 - Y6)

## 1. Ngữ cảnh & Mục tiêu
* **Giai đoạn:** Tuần 6 (Y6) - Nhờ AI rà soát tổng thể (Code Review) toàn bộ mã nguồn kiểm thử (JUnit 5, Selenium POM, TestNG, CI/CD và tài liệu) trước khi đóng gói và bảo vệ Assignment.

## 2. Câu lệnh đã gửi cho AI (Prompt)
> "Hãy thực hiện code review toàn bộ mã nguồn kiểm thử trong dự án `SOF309_SD21308_TV00480_MACHAI` theo các tiêu chí: tính dễ bảo trì của Page Object Model, loại bỏ `Thread.sleep()`, độ bao phủ giá trị biên và bảo mật, kiểm soát độ dài file, loại bỏ mã thừa và đảm bảo không rò rỉ thông tin nhạy cảm."

## 3. Kết quả do AI sinh ra (Raw Output - Tóm tắt)
* Các nhận xét và đề xuất chính từ phiên review:
  1. **Trùng lặp thao tác WebDriverWait:** Nếu mỗi Page Object tự tạo `WebDriverWait` và lặp lại `clear()`/`sendKeys()` sẽ khó bảo trì -> đề xuất gom vào lớp cha `BasePage`.
  2. **Quản lý vòng đời Driver & Ảnh lỗi:** Cần tách `DriverManager` dùng `ThreadLocal<WebDriver>` để sẵn sàng chạy song song và tránh rò rỉ phiên trình duyệt khi test ném ngoại lệ.
  3. **Tránh phụ thuộc thư viện dư thừa:** Không cần thêm `commons-io` chỉ để copy file ảnh screenshot; dùng trực tiếp `java.nio.file.Files.copy`.
  4. **An toàn bí mật khi tích hợp Web cũ:** Không copy nguyên trạng `email.properties`, `sepay.properties`, `persistence.xml` từ bản zip lên GitHub; chuyển sang `.example` với giá trị placeholder và đưa file thật vào `.gitignore`.
  5. **Độ dài và cấu trúc file:** Giữ mọi lớp logic và lớp test dưới 300 dòng, đặt tên hàm và `@DisplayName` gắn liền mã `TC_*` trong `docs/TEST_CASES.md`.

## 4. Chỉnh sửa của Sinh viên & Lý do sửa
* **Các cải tiến đã thực hiện sau Code Review:**
  1. Chuẩn hóa 6 lớp Page Object (`LoginPage`, `RegisterPage`, `ForgotPasswordPage`, `ProductPage`, `PromotionPage`, `EmployeePage`) kế thừa `BasePage`; 100% thao tác chờ dùng `WebDriverWait`, loại bỏ hoàn toàn `Thread.sleep()`.
  2. Giữ trọn 100% lớp Java tự viết dưới 200 dòng (lớp dài nhất là `AuthControllerTest.java` 188 dòng), không còn biến/import thừa hay câu lệnh debug.
  3. Bổ sung kiểm tra bảo mật vào Unit Test: Open Redirect (`returnUrl`), chặn upload file thực thi (`.jsp`, `.exe`, `.svg`), giới hạn 5 lần sai OTP và băm mật khẩu PBKDF2.
  4. Đã kiểm tra đủ 6 tệp minh chứng trong `docs/ai-logs/` (`01` đến `06`) và dàn ý thuyết trình bảo vệ tại `docs/SLIDE_OUTLINE_BAO_VE.md`.
