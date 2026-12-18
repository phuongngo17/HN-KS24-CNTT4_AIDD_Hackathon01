# AGENTS.md — Quy ước kỹ thuật dự án HomeNest Booking

Tài liệu này định nghĩa các quy ước bắt buộc, kiểm chứng được cho mọi kỹ sư và AI agent khi làm việc trên dự án `homenest-booking/`.

---

## 1. Kiến trúc & Công nghệ (Stack)

- **Backend** (`homenest-booking/backend/`):
  - Java 17 (Gradle toolchain 17), Spring Boot `3.3.5`, Spring Web, Spring Data JPA, `mysql-connector-j`.
  - Build/run bằng Gradle Wrapper: `.\gradlew.bat bootRun` (Windows PowerShell) từ thư mục `homenest-booking/backend/`.
  - Cổng mặc định: `http://localhost:8080`.
  - Hibernate DDL: `spring.jpa.hibernate.ddl-auto=update`, `spring.jpa.open-in-view=false`.
- **Database** (`homenest-booking/database/`):
  - MySQL 8, database `homenest_db` (`utf8mb4_unicode_ci`).
  - Tệp khởi tạo & dữ liệu mẫu: `homenest-booking/database/init.sql`.
- **Frontend** (`homenest-booking/frontend/`):
  - React `18.3.1` + Vite `5.4.10`, CSS thuần (`src/styles.css`).
  - Cổng dev: `http://localhost:5173`, proxy `/api` → `http://localhost:8080` (cấu hình trong `vite.config.js`).
  - Build kiểm chứng: `npm run build` trong `homenest-booking/frontend/`.

---

## 2. Ngày hệ thống (`HOMENEST_TODAY`) & Chống Hardcode

- `backend/src/main/resources/application.properties` nạp biến môi trường từ `homenest-booking/.env` qua dòng:
  ```properties
  spring.config.import=optional:file:../.env[.properties]
  homenest.today=${HOMENEST_TODAY:2026-12-18}
  ```
- **Bắt buộc chạy backend từ thư mục `homenest-booking/backend/`** để `../.env` được nạp đúng.
- Mọi nghiệp vụ liên quan đến ngày hiện tại **BẮT BUỘC** đọc qua `BookingService.getToday()` (tiêm từ `@Value("${homenest.today:2026-12-18}")`).
- **TUYỆT ĐỐI KHÔNG**:
  - Không dùng `LocalDate.now()` hay `new Date()` trong logic nghiệp vụ backend.
  - Không hardcode ngày `2026-12-18`, không hardcode `id` phòng/đơn đặt, không hardcode số tiền VND hoặc số lượng phòng cố định (`8`) trong mã nguồn. Khi chấm điểm, hệ thống sẽ chạy trên bộ dữ liệu và giá trị `HOMENEST_TODAY` khác.
- Trên Frontend, luôn lấy ngày hệ thống từ `GET /api/health` (`response.today`) thay vì hardcode.

---

## 3. Chuẩn phản hồi lỗi & HTTP Status

Mọi lỗi API đều phải ném `ApiException(HttpStatus, message)` và được `GlobalExceptionHandler` trả về đúng định dạng JSON:

```json
{ "error": "<Thông điệp lỗi rõ ràng>" }
```

Quy ước mã trạng thái HTTP:
- **`400 Bad Request`**: Dữ liệu đầu vào sai định dạng, thiếu trường bắt buộc, JSON không hợp lệ, tham số query không hợp lệ (`date` sai định dạng `YYYY-MM-DD`, `minNights` không phải số nguyên hoặc `< 1`, `status` không thuộc `BookingStatus`), ngày nhận phòng mới `< today` hoặc trùng ngày cũ.
- **`404 Not Found`**: Không tìm thấy tài nguyên theo `id` (ví dụ: `bookingId` hoặc `roomId` không tồn tại trong DB).
- **`409 Conflict`**: Vi phạm điều kiện trạng thái hoặc xung đột nghiệp vụ (ví dụ: trùng lịch phòng với đơn `BOOKED`/`CHECKED_IN` khác, nhận phòng khi đơn không ở trạng thái `BOOKED` hoặc chưa đến ngày/đã quá ngày trả phòng, đổi ngày vượt quá 2 lần hoặc đã qua ngày nhận phòng cũ, huỷ đơn không ở trạng thái `BOOKED`, đổi phòng khác hạng hoặc phòng đích đã có khách).

Lưu ý: Các tham số query như `date`, `minNights`, `status` cần được kiểm tra chủ động để luôn trả về `400` với `{ "error": "..." }` thay vì trang lỗi mặc định của Spring.

---

## 4. Quy ước đặt tên (English Naming Convention)

- **Database (MySQL)**: Tiếng Anh, `snake_case`, số nhiều cho tên bảng (`rooms`, `bookings`, `booking_date_changes`). Tên cột dùng `snake_case` (`booking_id`, `old_check_in_date`, `new_check_in_date`, `change_fee`, `changed_date`).
- **Java Backend**: Tiếng Anh.
  - Lớp/Enum/DTO: `PascalCase` (`BookingService`, `BookingDateChange`, `RescheduleBookingRequest`, `DailyReportResponse`).
  - Phương thức/Biến/JSON field: `camelCase` (`checkInBooking`, `changeRoom`, `minNights`, `occupancyRate`).
- **REST API**: Tiếng Anh, `kebab-case` cho đường dẫn (`/api/bookings/{id}/check-in`, `/api/bookings/{id}/reschedule`, `/api/bookings/{id}/changes`, `/api/bookings/{id}/cancel`, `/api/bookings/{id}/change-room`, `/api/reports/daily`).
- **Giao diện người dùng (UI)**: Nhãn hiển thị tiếng Việt thống nhất với `frontend/src/App.jsx` hiện có.

---

## 5. Quy tắc tính tiền & làm tròn

- **Tiền tệ (VND)**:
  - Lưu trữ và tính toán dưới dạng số nguyên `int` (Java) / `INT` (MySQL), đơn vị VND.
  - Khi tính phần trăm phí (10%, 25% trên `roomCharge`), làm tròn đến đồng gần nhất theo chuẩn `RoundingMode.HALF_UP` (0.5 làm tròn lên), không cắt phần thập phân bằng phép chia nguyên.
- **Công suất phòng (`occupancyRate`, đơn vị `%`)**:
  - Làm tròn đến số nguyên gần nhất theo `RoundingMode.HALF_UP` (0.5 làm tròn lên).
  - Ví dụ kiểm chứng: `3 / 8 = 37.5%` → `38`.
  - Nếu `totalRooms == 0`, trả về `0` (tránh chia cho 0).

---

## 6. Ràng buộc an toàn & Tương thích ngược

- **CẤM sửa hoặc commit**:
  - `homenest-booking/.env` (đã có trong `.gitignore`, tuyệt đối không sửa nội dung hoặc đưa vào git).
  - `sample-agent.diff` (tài liệu đề bài phục vụ mục 4.4, tuyệt đối không chỉnh sửa).
- **KHÔNG làm hỏng các API hiện có**:
  - `GET /api/health` → `{ "ok": true, "today": "YYYY-MM-DD" }`
  - `GET /api/rooms` → `{ "rooms": [...] }`
  - `GET /api/bookings` → `{ "bookings": [...] }` (giữ nguyên hợp đồng JSON và các tham số `status`, `date`; chỉ sửa logic `date` và bổ sung tham số tuỳ chọn `minNights`).
  - `POST /api/bookings` → `201 Created`, `{ "booking": { ... } }`
- **CORS**: `CorsConfig.java` hiện cho phép `GET, POST, PUT, DELETE, OPTIONS` từ `http://localhost:5173`. Ưu tiên dùng `POST` cho các API hành động nghiệp vụ (hoặc bổ sung `PATCH` vào `CorsConfig` nếu cần).
- **Không thêm thư viện bên thứ ba** nếu Spring Boot Starter Web / Data JPA và React hiện có đã đáp ứng đầy đủ.
