# PLAN.md — Kế hoạch triển khai theo từng bước

Kế hoạch chia làm 4 bước độc lập, mỗi bước kết thúc bằng kiểm chứng thực tế qua API (`curl.exe` trên Windows PowerShell) và giao diện Web trước khi chuyển sang bước tiếp theo.

> **Lưu ý khi chạy kiểm tra**:
> - Luôn khởi động Backend từ `homenest-booking/backend/`: `.\gradlew.bat bootRun`
> - Khởi động Frontend từ `homenest-booking/frontend/`: `npm run dev`
> - Trên Windows PowerShell, dùng `curl.exe` (không dùng alias `curl` của `Invoke-WebRequest`) và dùng `\"` cho JSON payload.

---

## Bước 1 — Mục 4.1: Sửa lọc `date`, thêm lọc `minNights` & API nhận phòng (Backend + Frontend)

### Tệp cần sửa
- **Backend**:
  - `homenest-booking/backend/src/main/java/com/homenest/service/BookingService.java`
    - Sửa điều kiện lọc `date` thành `!b.getCheckInDate().isAfter(targetDate) && b.getCheckOutDate().isAfter(targetDate)`.
    - Bổ sung tham số `minNightsFilter` (parse chuỗi → số nguyên `>= 1`, sai → `400`), lọc theo `ChronoUnit.DAYS.between(checkInDate, checkOutDate) >= minNights`.
    - Thêm `checkInBooking(Long id)` kiểm tra tồn tại (`404`), trạng thái `BOOKED` (`409`), và `checkInDate <= TODAY < checkOutDate` (`409`).
  - `homenest-booking/backend/src/main/java/com/homenest/controller/BookingController.java`
    - Thêm `@RequestParam(required = false) String minNights` vào `listBookings`.
    - Thêm `@PostMapping("/{id}/check-in")`.
- **Frontend**:
  - `homenest-booking/frontend/src/api/bookingsApi.js`: Cập nhật `fetchBookings` hỗ trợ `minNights`, thêm `checkInBooking(id)`.
  - `homenest-booking/frontend/src/App.jsx`: Thêm ô lọc "Số đêm tối thiểu", thêm cột "Thao tác" với nút **Nhận phòng** cho các đơn `BOOKED`.

### Kiểm tra sau Bước 1
```powershell
# 1. Lọc date=2026-12-18 (phải có đơn #1, #3, #14; không có #4)
curl.exe -i "http://localhost:8080/api/bookings?date=2026-12-18"

# 2. Lọc minNights hợp lệ (>= 3 đêm)
curl.exe -i "http://localhost:8080/api/bookings?minNights=3"

# 3. Lọc minNights sai (0, âm, chữ) -> 400
curl.exe -i "http://localhost:8080/api/bookings?minNights=0"
curl.exe -i "http://localhost:8080/api/bookings?minNights=abc"

# 4. Nhận phòng đơn #1 (2026-12-18, BOOKED) -> 200 CHECKED_IN
curl.exe -i -X POST "http://localhost:8080/api/bookings/1/check-in"

# 5. Nhận phòng đơn #2 (2026-12-19, chưa tới ngày) -> 409
curl.exe -i -X POST "http://localhost:8080/api/bookings/2/check-in"

# 6. Nhận phòng đơn không tồn tại -> 404
curl.exe -i -X POST "http://localhost:8080/api/bookings/999/check-in"
```
- **Thao tác UI**: Mở `http://localhost:5173`, chọn lọc đêm `2026-12-18` (thấy đơn `#1, #3, #14`), nhập `Số đêm tối thiểu = 3`, thử bấm **Nhận phòng** trên đơn `#14` (thành công) và đơn `#2` (hiển thị banner lỗi).

---

## Bước 2 — Mục 4.2: Đổi ngày nhận phòng & Lịch sử đổi ngày (MySQL + Backend + Frontend)

### Tệp cần tạo / sửa
- **Database**:
  - `homenest-booking/database/init.sql`: Thêm DDL tạo bảng `booking_date_changes` (khoá ngoại tới `bookings(id)`).
- **Backend**:
  - Tạo mới `homenest-booking/backend/src/main/java/com/homenest/model/BookingDateChange.java` (JPA Entity ánh xạ bảng `booking_date_changes`).
  - Tạo mới `homenest-booking/backend/src/main/java/com/homenest/repository/BookingDateChangeRepository.java` (`findByBookingIdOrderByIdAsc`, `findByChangedDate`).
  - Tạo mới `homenest-booking/backend/src/main/java/com/homenest/dto/RescheduleBookingRequest.java` (`newCheckInDate`).
  - Cập nhật `BookingService.java`: Thêm `@Transactional rescheduleBooking(Long id, RescheduleBookingRequest request)` và `listBookingChanges(Long id)`.
  - Cập nhật `BookingController.java`: Thêm `POST /api/bookings/{id}/reschedule` và `GET /api/bookings/{id}/changes`.
- **Frontend**:
  - `bookingsApi.js`: Thêm `rescheduleBooking(id, newCheckInDate)` và `fetchBookingChanges(id)`.
  - `App.jsx` (+ `styles.css` nếu cần): Thêm thao tác **Đổi ngày** (chọn ngày nhận phòng mới) và **Lịch sử** (hiển thị danh sách các lần đổi ngày của đơn).

### Kiểm tra sau Bước 2
```powershell
# 1. Báo trước >= 7 ngày (đơn #5: 12-27 -> đổi sang 12-28, phí 0)
curl.exe -i -X POST "http://localhost:8080/api/bookings/5/reschedule" -H "Content-Type: application/json" -d "{\"newCheckInDate\":\"2026-12-28\"}"

# 2. Báo trước 3-6 ngày (đơn #6: 12-22 -> đổi sang 12-26, phí 10% = 165000)
curl.exe -i -X POST "http://localhost:8080/api/bookings/6/reschedule" -H "Content-Type: application/json" -d "{\"newCheckInDate\":\"2026-12-26\"}"

# 3. Báo trước 0-2 ngày (đơn #7: 12-20 -> đổi sang 12-21, phí 25% = 450000)
curl.exe -i -X POST "http://localhost:8080/api/bookings/7/reschedule" -H "Content-Type: application/json" -d "{\"newCheckInDate\":\"2026-12-21\"}"

# 4. Trùng lịch đơn khác cùng phòng (đơn #7 đổi sang 12-23 -> trùng #8 12-24..12-26 -> 409)
curl.exe -i -X POST "http://localhost:8080/api/bookings/7/reschedule" -H "Content-Type: application/json" -d "{\"newCheckInDate\":\"2026-12-23\"}"

# 5. Đổi lần thứ 3 (đơn #9 đã changeCount=2 -> 409)
curl.exe -i -X POST "http://localhost:8080/api/bookings/9/reschedule" -H "Content-Type: application/json" -d "{\"newCheckInDate\":\"2026-12-26\"}"

# 6. Ngày mới sai / quá khứ -> 400
curl.exe -i -X POST "http://localhost:8080/api/bookings/5/reschedule" -H "Content-Type: application/json" -d "{\"newCheckInDate\":\"2026-12-10\"}"

# 7. Đã qua ngày nhận phòng cũ (đơn #14 nhận 12-17 -> 409)
curl.exe -i -X POST "http://localhost:8080/api/bookings/14/reschedule" -H "Content-Type: application/json" -d "{\"newCheckInDate\":\"2026-12-20\"}"

# 8. Xem lịch sử đổi ngày của đơn #6 -> 200
curl.exe -i "http://localhost:8080/api/bookings/6/changes"
```
- **Thao tác UI**: Thực hiện đổi ngày cho một đơn `BOOKED`, kiểm tra cột `Phí đổi` cập nhật và bấm **Lịch sử** để xem bản ghi mới.

---

## Bước 3 — Mục 4.3: Huỷ đơn, Đổi phòng cùng hạng & Báo cáo ngày (Backend + Frontend)

### Tệp cần tạo / sửa
- **Backend**:
  - Tạo mới `homenest-booking/backend/src/main/java/com/homenest/dto/ChangeRoomRequest.java` (`newRoomId`).
  - Tạo mới `homenest-booking/backend/src/main/java/com/homenest/dto/DailyReportResponse.java`.
  - Tạo mới `homenest-booking/backend/src/main/java/com/homenest/controller/ReportController.java` (`GET /api/reports/daily`).
  - Cập nhật `BookingService.java`: Thêm `cancelBooking(Long id)`, `changeRoom(Long id, ChangeRoomRequest request)`, và `getDailyReport(String dateStr)`.
  - Cập nhật `BookingController.java`: Thêm `POST /api/bookings/{id}/cancel` và `POST /api/bookings/{id}/change-room`.
- **Frontend**:
  - `bookingsApi.js`: Thêm `cancelBooking(id)`, `changeRoom(id, newRoomId)`, `fetchDailyReport(date)`.
  - `App.jsx`:
    - Thêm nút **Huỷ đơn** (hiển thị phí phạt / hoàn tiền), nút **Đổi phòng** (chọn phòng mới cùng hạng cho đơn `BOOKED`/`CHECKED_IN`).
    - Thêm thẻ **Báo cáo theo ngày** (chọn ngày mặc định là `today`, hiển thị công suất %, số phòng đang ở, doanh thu phòng, phí đổi, phí huỷ, tổng doanh thu, lượt nhận/trả/huỷ).

### Kiểm tra sau Bước 3
```powershell
# 1. Huỷ báo trước >= 7 ngày (đơn #5 -> cancelFee=0, refundAmount=1000000)
curl.exe -i -X POST "http://localhost:8080/api/bookings/5/cancel"

# 2. Huỷ báo trước 3-6 ngày (đơn #6 -> phạt 1 đêm = 550000, refundAmount=1100000)
curl.exe -i -X POST "http://localhost:8080/api/bookings/6/cancel"

# 3. Huỷ báo trước 0-2 ngày, đơn 1 đêm (đơn #13 -> phạt tối đa 1 đêm = 850000, refundAmount=0)
curl.exe -i -X POST "http://localhost:8080/api/bookings/13/cancel"

# 4. Huỷ đơn không ở trạng thái BOOKED (đơn #3 CHECKED_IN -> 409)
curl.exe -i -X POST "http://localhost:8080/api/bookings/3/cancel"

# 5. Đổi phòng cùng hạng thành công (đơn #3 Room 201 DELUXE -> Room 203 id=7 DELUXE)
curl.exe -i -X POST "http://localhost:8080/api/bookings/3/change-room" -H "Content-Type: application/json" -d "{\"newRoomId\":7}"

# 6. Đổi phòng khác hạng (đơn #3 DELUXE -> Room 101 id=1 STANDARD -> 409)
curl.exe -i -X POST "http://localhost:8080/api/bookings/3/change-room" -H "Content-Type: application/json" -d "{\"newRoomId\":1}"

# 7. Báo cáo theo ngày (2026-12-18) -> 200
curl.exe -i "http://localhost:8080/api/reports/daily?date=2026-12-18"

# 8. Báo cáo sai tham số / thiếu tham số -> 400
curl.exe -i "http://localhost:8080/api/reports/daily?date=invalid"
curl.exe -i "http://localhost:8080/api/reports/daily"
```
- **Thao tác UI**: Thử huỷ đơn, đổi phòng cùng hạng cho đơn `#3`, và xem thẻ Báo cáo ngày `2026-12-18` (kiểm tra số liệu khớp với API).

---

## Bước 4 — Kiểm thử tích hợp, kiểm tra tương thích ngược & Build Frontend

### Các việc cần làm
1. Nạp lại dữ liệu sạch từ `homenest-booking/database/init.sql` (dừng backend trước khi chạy SQL, sau đó khởi động lại backend).
2. Chạy kiểm thử hồi quy cho các API gốc (`GET /api/health`, `GET /api/rooms`, `GET /api/bookings`, `POST /api/bookings`) và toàn bộ ca kiểm thử 4.1, 4.2, 4.3 (ghi nhận đầu vào/đầu ra phục vụ báo cáo).
3. Chạy kiểm thử backend (nếu có unit/integration test):
   ```powershell
   cd homenest-booking\backend
   .\gradlew.bat test
   ```
4. Build kiểm chứng frontend không lỗi:
   ```powershell
   cd homenest-booking\frontend
   npm run build
   ```
5. Kiểm tra phạm vi thay đổi Git (`git status`, `git diff --stat`), đảm bảo không sửa `.env`, không sửa `sample-agent.diff`, và không có tệp rác ngoài phạm vi.
