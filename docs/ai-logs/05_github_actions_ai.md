# Nhật ký AI: Cấu hình CI/CD với GitHub Actions & Headless Chrome (Tuần 5 - Y5)

## 1. Ngữ cảnh & Mục tiêu
* **Giai đoạn:** Tuần 5 (Y5) - Tự động hóa việc chạy bộ kiểm thử JUnit 5 (Smoke & Controller Unit Tests) và TestNG (`testng.xml`) trên GitHub Actions, đảm bảo hỗ trợ Chrome Headless và tải lên Artifacts báo cáo kiểm thử cùng ảnh chụp lỗi.

## 2. Câu lệnh đã gửi cho AI (Prompt)
> "Hãy nâng cấp tệp `.github/workflows/test.yml` cho dự án Maven `SOF309_SD21308_TV00480_MACHAI` trên JDK 17 (`ubuntu-latest`) sao cho:
> - Kích hoạt khi `push` hoặc `pull_request` vào `main`/`master` và cho phép chạy thủ công (`workflow_dispatch`).
> - Tuân thủ nguyên tắc ít đặc quyền (`permissions: contents: read`).
> - Chạy lần lượt: JUnit 5 nhóm `smoke` (`mvn -B clean test -Dgroups=smoke`), toàn bộ Unit Test Controller (`mvn -B test -Dtest=*ControllerTest`), và TestNG Suite (`mvn -B test -Ptestng`).
> - Luôn upload `target/surefire-reports/` và `screenshots/` lên Artifacts (`test-execution-results`) kể cả khi có ca test thất bại."

## 3. Kết quả do AI sinh ra (Raw Output - Tóm tắt)
* AI sinh workflow YAML sử dụng `actions/checkout@v4`, `actions/setup-java@v4` (Temurin JDK 17 + Maven cache), chạy lệnh Maven batch mode (`-B`) và bước `actions/upload-artifact@v4` với điều kiện `if: always()`.

## 4. Chỉnh sửa của Sinh viên & Lý do sửa
* **Các điểm đã rà soát và tinh chỉnh:**
  1. Thêm nhánh `"feat/**"` vào trigger `push` để kiểm tra pipeline ngay trên nhánh làm việc trước khi tạo Pull Request vào `main`.
  2. Thêm `if-no-files-found: warn` cho bước `upload-artifact` kết hợp tạo tệp `screenshots/.gitkeep` để bước đóng gói Artifacts luôn thành công ngay cả khi không có ca test nào fail sinh ảnh `.png`.
  3. Kiểm tra `DriverManager.java` đảm bảo tự động bật `--headless=new`, `--no-sandbox`, `--disable-dev-shm-usage` khi biến môi trường `CI=true` do GitHub Actions cung cấp.
  4. Không đưa bất kỳ tệp cấu hình bí mật (`email.properties`, `sepay.properties`, `persistence.xml`) nào vào repository; chỉ cung cấp tệp mẫu `.example` và chặn qua `.gitignore`.
